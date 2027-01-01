import assert from 'node:assert/strict';
import { execFileSync, spawn } from 'node:child_process';
import { randomUUID } from 'node:crypto';
import { once } from 'node:events';
import { closeSync, mkdtempSync, openSync, readdirSync, readFileSync, realpathSync, rmSync, writeFileSync } from 'node:fs';
import { createServer } from 'node:net';
import { tmpdir } from 'node:os';
import { dirname, join, resolve } from 'node:path';
import { setTimeout as delay } from 'node:timers/promises';
import { fileURLToPath } from 'node:url';

const root = fileURLToPath(new URL('../', import.meta.url));
const host = '127.0.0.1';

function bootJar() {
    const target = join(root, 'cat-boot/target');
    const jars = readdirSync(target).filter(name => /^cat-boot-\d+(\.\d+)+(-SNAPSHOT)?\.jar$/.test(name));
    assert.equal(jars.length, 1, 'Expected one cat-boot jar. Run mvn clean verify first.');
    return join(target, jars[0]);
}

async function freePort() {
    const server = createServer().listen(0, host);
    await once(server, 'listening');
    const { port } = server.address();
    server.close();
    await once(server, 'close');
    return port;
}

export async function eventually(check, timeout = 15000) {
    const deadline = Date.now() + timeout;
    for (;;) {
        try {
            return await check();
        } catch (error) {
            console.warn('CAT regression check failed during polling.', error);
            if (Date.now() >= deadline) throw error;
            await delay(250);
        }
    }
}

async function launch(children, cwd, file, args, logName, env = process.env) {
    const log = openSync(join(cwd, logName), 'w');
    try {
        const child = spawn(file, args, { cwd, env, windowsHide: true, stdio: ['ignore', log, log] });
        await once(child, 'spawn');
        children.push(child);
    } finally {
        closeSync(log);
    }
}

async function initDatabase(children, home, bin, port, http, tcp) {
    const data = join(home, 'mysql');
    const options = { cwd: home, windowsHide: true, timeout: 30000, stdio: 'pipe', encoding: 'utf8' };
    execFileSync(join(bin, 'mysql_install_db.exe'), ['--datadir=' + data, '--port=' + port], options);
    await launch(children, home, join(bin, 'mysqld.exe'), [
        '--no-defaults', '--basedir=' + dirname(bin), '--datadir=' + data,
        '--bind-address=' + host, '--port=' + port, '--console'
    ], 'mariadb.log');

    const sql = input => execFileSync(join(bin, 'mysql.exe'), [
        '--no-defaults', '--protocol=tcp', '--host=' + host, '--port=' + port, '--user=root',
        '--connect-timeout=2', '--default-character-set=utf8mb4', '--batch', '--raw', '--skip-column-names'
    ], { ...options, input });
    const actual = await eventually(() => sql('SELECT @@datadir;').trim());
    assert.equal(realpathSync(actual), realpathSync(data), 'Expected a private test database');

    const config = readFileSync(join(root, 'cat-core/src/main/resources/config/server-config.xml'), 'utf8')
        .replace('127.0.0.1:8080', host + ':' + http)
        .replace('/data/appdatas/cat/bucket/', join(home, 'bucket').replaceAll('\\', '/').replaceAll('&', '&amp;') + '/')
        .replace(/name="(job|send|alarm)-machine" value="true"/g, 'name="$1-machine" value="false"');
    const router = readFileSync(join(root, 'cat-home/src/main/resources/config/routerConfig.xml'), 'utf8')
        .replaceAll('port="2280"', `port="${tcp}"`);
    const schema = readFileSync(join(root, 'script/CatApplication.sql'), 'utf8');
    sql(`CREATE DATABASE cat CHARACTER SET utf8mb4; USE cat;\n${schema}\n` +
        `INSERT INTO t_config(name, content) VALUES ('server-config', X'${Buffer.from(config).toString('hex')}'),` +
        `('routerConfig', X'${Buffer.from(router).toString('hex')}'),` +
        `('domainGroup', '<domain-group><domain id="orders">
            <group id="primary"><ip>127.0.0.1</ip></group>
            <group id="secondary"><ip>127.0.0.2</ip></group>
        </domain></domain-group>');`);
    return sql;
}

async function stop(child) {
    if (child.exitCode === null && child.signalCode === null) {
        const stopped = once(child, 'exit');
        child.kill();
        await stopped;
    }
}

export async function startCat(t) {
    const jar = bootJar();
    const initialJar = process.env.CAT_TEST_BASELINE_JAR ? realpathSync(process.env.CAT_TEST_BASELINE_JAR) : jar;
    const bin = resolve(process.env.CAT_TEST_MYSQL_BIN || 'C:/xampp/mysql/bin');
    const java = process.env.JAVA_HOME ? join(process.env.JAVA_HOME, 'bin/java.exe') : 'java';
    const [db, http, tcp] = await Promise.all([freePort(), freePort(), freePort()]);
    const temp = realpathSync(tmpdir());
    const home = mkdtempSync(join(temp, 'cat-regression-'));
    const children = [];
    let failed = false;
    t.afterEach(subtest => {
        if (!subtest.passed) failed = true;
    });
    t.after(async () => {
        for (const child of children.reverse()) {
            await stop(child);
        }
        if (failed || !t.passed) {
            t.diagnostic('Test logs and data: ' + home);
        } else {
            assert.equal(dirname(realpathSync(home)), temp);
            rmSync(home, { recursive: true, maxRetries: 5 });
        }
    });

    const sql = await initDatabase(children, home, bin, db, http, tcp);
    const datasource = readFileSync(join(root, 'docker/datasources.xml'), 'utf8')
        .replace('MYSQL_URL', host).replace('MYSQL_PORT', String(db)).replace('MYSQL_SCHEMA', 'cat')
        .replace('MYSQL_USERNAME', 'root').replace('MYSQL_PASSWD', '');
    const client = readFileSync(join(root, 'docker/client.xml'), 'utf8')
        .replace('2280', String(tcp)).replace('8080', String(http));
    writeFileSync(join(home, 'datasources.xml'), datasource);
    writeFileSync(join(home, 'client.xml'), client);
    const password = randomUUID();
    async function launchCat(logName, authType = 'ADMIN_PWD', serverJar = jar) {
        await launch(children, home, java, [
            '-Dcat.home=' + home, '-Duser.home=' + home, '-Dcat.boot.baseDir=' + join(home, 'tomcat'),
            // CAT uses host.ip to resolve loopback report endpoints.
            '-Duser.timezone=Asia/Shanghai', '-Dhost.ip=' + host, '-Dserver.address=' + host, '-Dserver.port=' + http,
            '-Dcat.tcp.port=' + tcp, '-jar', serverJar
        ], logName, { ...process.env, CAT_AUTH_TYPE: authType, CAT_ADMIN_PWD: password });
        await eventually(async () => assert.equal((await get('health')).status, 'UP'), 90000);
    }

    let restartCount = 0;
    async function restart(afterStop, authType) {
        const checkpoint = await request('mvc/r/home', { op: 'checkpoint' }, 'GET', {
            signal: AbortSignal.timeout(90000)
        });
        assert.equal(checkpoint.status, 200, checkpoint.url);
        await checkpoint.text();
        await stop(children.at(-1));
        await afterStop?.(home);
        await launchCat(`restart-${++restartCount}.log`, authType);
    }

    const request = async (path, params = {}, method = 'GET', options = {}) => {
        const url = new URL(`http://${host}:${http}/cat/${path}`);
        url.search = new URLSearchParams(params);
        return fetch(url, { signal: AbortSignal.timeout(15000), ...options, method, redirect: 'manual' });
    };
    const login = (path, rtnUrl, account = 'admin') => request(path, {}, 'POST', {
        body: new URLSearchParams({ account, password, rtnUrl })
    });
    const get = async (path, params) => {
        const response = await request('mvc/' + path, params);
        assert.equal(response.status, 200, response.url);
        return response.json();
    };
    await launchCat('boot.log', 'ADMIN_PWD', initialJar);
    return { tcp, get, request, login, sql, restart };
}
