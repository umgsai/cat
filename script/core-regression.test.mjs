import assert from 'node:assert/strict';
import { once } from 'node:events';
import { cpSync } from 'node:fs';
import { createConnection } from 'node:net';
import { join } from 'node:path';
import { test } from 'node:test';
import { setTimeout as delay } from 'node:timers/promises';
import { eventually, startCat } from './core-test-server.mjs';

const hour = 3600000;
const ip = '127.0.0.1';
const domain = 'orders';

function timestamp(time) {
    // PT1 timestamps are always GMT+8, regardless of the machine running the test.
    return new Date(time + 8 * hour).toISOString().slice(0, 23).replace('T', ' ');
}

function frame(text) {
    const body = Buffer.from(text);
    const size = Buffer.alloc(4);
    size.writeUInt32BE(body.length);
    return Buffer.concat([size, body]);
}

function message(time, app, host, index, lines) {
    const id = `${app}-7f00000${host}-${Math.floor(time / hour)}-${index}`;
    const header = ['PT1', app, 'node' + host, '127.0.0.' + host, 'main', '42', 'worker', id, '', '', ''];
    return { id, bytes: frame([header.join('\t'), ...lines].join('\n') + '\n') };
}

function order(time, app, host, index, duration, failed = false) {
    const start = timestamp(time);
    const path = '/orders/' + (100 + index);
    const status = failed ? 'ERROR' : '0';
    const lines = [
        `t${start}\tURL\t${path}\t`,
        `A${start}\tSQL\tfindOrder\t0\t3000us\torder-${index}\t`,
        `E${start}\tCache\tlookup\t0\thit\t`
    ];
    if (failed) lines.push(`E${start}\tException\tOrderException\tERROR\tfailed-order-订单-${index}\t`);
    lines.push(`T${timestamp(time + duration)}\tURL\t${path}\t${status}\t${duration * 1000}us\trequest-${index}\t`);
    return message(time, app, host, index, lines);
}

function checkout(time) {
    const start = timestamp(time);
    return message(time, 'checkout', 1, 5, [
        `t${start}\tURL\t/checkout/confirm\t`,
        `A${start}\tCache.Redis\tcart:get\t0\t1000us\t\t`,
        `A${start}\tCache.Redis\tcart:get\t0\t3000us\t\t`,
        `E${start}\tCache.Redis\tcart:missed\t0\tmiss\t`,
        `A${start}\tSQL\treadCart\t0\t6000us\t\t`,
        `T${timestamp(time + 20)}\tURL\t/checkout/confirm\t0\t20000us\t\t`
    ]);
}

function rpc(time, host, index, duration, status) {
    const start = timestamp(time);
    return message(time, 'storefront', host, index, [
        `t${start}\tPigeonCall\tInventory.reserve\t`,
        `E${start}\tPigeonCall.server\t10.0.0.8:8080\t0\t\t`,
        `E${start}\tPigeonCall.app\tinventory\t0\t\t`,
        `T${timestamp(time + duration)}\tPigeonCall\tInventory.reserve\t${status}\t${duration * 1000}us\t\t`
    ]);
}

function storageQuery(time, index, method, duration, status) {
    const start = timestamp(time);
    return message(time, 'storeapp', 1, index, [
        `t${start}\tSQL\tstoreQuery\t`,
        `E${start}\tSQL.Method\t${method}\t0\t\t`,
        `E${start}\tSQL.Database\tjdbc:mysql://10.1.2.3:3306/shop\t0\t\t`,
        `T${timestamp(time + duration)}\tSQL\tstoreQuery\t${status}\t${duration * 1000}us\t\t`
    ]);
}

function heartbeat(time, host, threads) {
    const start = timestamp(time);
    const xml = `<status timestamp="${start}">` +
        `<runtime java-version="25" user-name="worker-${host}"><user-dir>/srv/fulfillment</user-dir>` +
        '<java-classpath>fulfillment.jar</java-classpath></runtime>' +
        '<message produced="0" overflowed="0" bytes="0"/>' +
        `<extension id="FrameworkThread"><extensionDetail id="HttpThread" value="${threads}"/></extension></status>`;
    return message(time, 'fulfillment', host, 8 + host, [`H${start}\tHeartbeat\tHeartbeat\t0\t${xml}\t`]);
}

async function send(port, first, ...rest) {
    const socket = createConnection({ host: ip, port });
    socket.setTimeout(5000, () => socket.destroy(new Error('TCP upload timed out')));
    await once(socket, 'connect');
    // Split the length prefix, then coalesce the remaining bytes with invalid and valid frames.
    socket.write(first.bytes.subarray(0, 2));
    const tail = Buffer.concat([first.bytes.subarray(2), frame(''), frame('XYZ'), ...rest.map(sample => sample.bytes)]);
    await Promise.all([once(socket, 'close'), delay(30).then(() => socket.end(tail))]);
}

test('CAT ingestion, real-time reports and Logview', async t => {
    const { tcp, get, request, login, sql, restart } = await startCat(t);
    // A fresh server has no previous-hour period for the completed-minute RPC samples.
    const elapsed = Date.now() % hour;
    if (elapsed < 60000) await delay(60000 - elapsed);
    const time = Date.now();
    const date = timestamp(time).slice(0, 13).replace(/[- ]/g, '');
    const query = { op: 'vueData', domain, date, ip };
    const success = order(time, domain, 1, 1, 10);
    const failure = order(time, domain, 1, 2, 30, true);
    const cart = checkout(time);
    // Dependency reports default to the last completed minute.
    const rpcTime = time - 60000;
    const rpcDate = timestamp(rpcTime).slice(0, 13).replace(/[- ]/g, '');
    await send(tcp, success, failure, order(time, domain, 2, 3, 50), order(time, 'billing', 1, 4, 90), cart,
        rpc(rpcTime, 1, 6, 10, '0'), rpc(rpcTime, 1, 7, 30, 'ERROR'), rpc(rpcTime, 2, 8, 50, '0'),
        heartbeat(time, 1, 12), heartbeat(time, 2, 35),
        storageQuery(time, 11, 'select', 4, '0'), storageQuery(time, 12, 'update', 20, 'ERROR'),
        storageQuery(time, 13, 'replace', 8, '0'));

    async function row(report, type, id, expectedCount, filter = {}) {
        return eventually(async () => {
            const { rows } = await get('r/' + report, { ...query, type, ...filter });
            const details = rows.filter(item => !item.totalRow);
            assert.deepEqual(details.map(item => item.id), [id], JSON.stringify(rows));
            assert.equal(details[0].totalCount, expectedCount, JSON.stringify(details));
            return details[0];
        });
    }

    await t.test('TCP framing and URL grouping preserve totals, failure ratio and latency', async () => {
        const url = await row('t', 'URL', '/orders/{num}', 2);
        assert.equal(url.failCount, 1);
        assert.equal(url.failPercent, 0.5);
        assert.deepEqual([url.min, url.avg, url.max], [10, 20, 30]);
        assert.equal(url.messageUrl, failure.id);
    });

    await t.test('Transaction filters isolate hosts and domains', async () => {
        const otherHost = await row('t', 'URL', '/orders/{num}', 1, { ip: '127.0.0.2' });
        assert.equal(otherHost.avg, 50);
        assert.equal(otherHost.failCount, 0);
        const all = await row('t', 'URL', '/orders/{num}', 3, { ip: 'All' });
        assert.equal(all.avg, 30);
        assert.equal(all.failCount, 1);
        const billing = await row('t', 'URL', '/orders/{num}', 1, { domain: 'billing' });
        assert.equal(billing.avg, 90);
        assert.equal(billing.failCount, 0);
    });

    await t.test('Nested SQL and cache events keep their own status', async () => {
        const sql = await row('t', 'SQL', 'findOrder', 2);
        assert.equal(sql.avg, 3);
        assert.equal(sql.failCount, 0);
        const cache = await row('e', 'Cache', 'lookup', 2);
        assert.equal(cache.failCount, 0);
        const error = await row('e', 'Exception', 'OrderException', 1);
        assert.equal(error.failCount, 1);
        assert.equal(error.messageUrl, failure.id);
    });

    await t.test('Problem links both failed URL and exception to the same trace', async () => {
        const { rows } = await eventually(async () => {
            const report = await get('r/p', query);
            assert.ok(report.rows.length >= 2, JSON.stringify(report.rows));
            return report;
        });
        for (const [type, name] of [['URL', '/orders/{num}'], ['error', 'OrderException']]) {
            const problem = rows.find(item => item.type === type);
            assert.equal(problem?.count, 1, JSON.stringify(rows));
            const detail = problem.statuses.find(item => item.status === name);
            assert.equal(detail?.count, 1, JSON.stringify(problem));
            assert.ok(detail.links.includes(failure.id), JSON.stringify(detail));
        }
    });

    async function checkLogview() {
        const log = id => eventually(async () => {
            const result = await get('r/m/' + id, query);
            assert.equal(result.messageId, id);
            assert.match(result.logView, /findOrder/);
            return result.logView;
        });
        const failed = await log(failure.id);
        assert.match(failed, /OrderException/);
        assert.match(failed, /failed-order-订单-2/);
        assert.match(failed, /request-2/);
        const passed = await log(success.id);
        assert.match(passed, /request-1/);
        assert.doesNotMatch(passed, /OrderException|request-2/);
    }

    await t.test('Logview retrieves the correct nested messages for each ID', checkLogview);

    const prefixes = ['', 'mvc/'];

    async function text(path, params, headers) {
        const response = await request(path, params, 'GET', { headers });
        assert.equal(response.status, 200, response.url);
        return response.text();
    }

    async function remoteReport(prefix, report, params) {
        const period = Math.floor(Date.now() / hour) === Math.floor(time / hour) ? 'CURRENT' : 'LAST';
        const response = await request(`${prefix}r/model/${report}/${domain}/${period}`, { op: 'xml', ...params });
        assert.equal(response.status, 200, response.url);
        assert.equal(response.headers.get('content-encoding'), 'gzip', response.url);
        assert.match(response.headers.get('content-type') || '', /^application\/xml/i);
        return response.text();
    }

    await t.test('Both model endpoints apply the same host, type and minute filters', async () => {
        const filter = { ip, type: 'URL', name: '/orders/{num}' };
        for (const prefix of prefixes) {
            const xml = await remoteReport(prefix, 'transaction', filter);
            assert.match(xml, /<transaction-report domain="orders"/);
            assert.deepEqual([...xml.matchAll(/<machine ip="([^"]+)"/g)].map(match => match[1]), [ip]);
            assert.match(xml, /<name id="\/orders\/\{num\}"[^>]*totalCount="2"[^>]*failCount="1"/);
            assert.doesNotMatch(xml, /<type id="SQL"/);
            assert.match(xml, /<range [^>]*count="2"/);
            const excluded = await remoteReport(prefix, 'transaction', { ...filter, min: 60, max: 61 });
            assert.match(excluded, /<name id="\/orders\/\{num\}"/);
            assert.doesNotMatch(excluded, /<range /);
        }
    });

    await t.test('Both transaction routes render links to application, configs and documents', async () => {
        for (const prefix of prefixes) {
            const path = prefix + 'r/t';
            const page = await text(path, { ...query, op: 'view' });
            for (const id of ['nav_application', 'nav_config', 'nav_document']) {
                assert.ok(page.includes(`id="${id}"`), `${path} is missing ${id}`);
            }
            assert.ok(page.includes('/cat/mvc/s/config?op=projects'), path);
            assert.ok(page.includes('/cat/mvc/r/home?op=view&docName=index'), path);
        }
    });

    await t.test('Both report pages and remote Logview resolve the failed trace', async () => {
        for (const prefix of prefixes) {
            const page = await text(prefix + 'r/t', { ...query, op: 'view', type: 'URL' });
            assert.ok(page.includes('/orders/{num}'));
            assert.ok(page.includes(failure.id));
            const log = await text(prefix + 'r/m/' + failure.id, { domain, ip });
            const fragment = await text(prefix + 'r/m/' + failure.id, { domain, ip, header: 'no' });
            assert.match(log, /<html\b/i);
            assert.doesNotMatch(fragment, /<html\b/i);
            const remote = await remoteReport(prefix, 'logview', { messageId: failure.id });
            for (const body of [log, fragment, remote]) {
                assert.match(body, /failed-order-订单-2/);
                assert.match(body, /findOrder/);
                assert.doesNotMatch(body, /request-1/);
            }
        }
    });

    await t.test('Vue transaction, documents and Logview deep links serve the packaged frontend', async () => {
        const entry = await text('assets/vue/index.html');
        assert.match(entry, /id="app"/);
        for (const path of ['mvc/vue/r/t', 'mvc/vue/r/home', 'mvc/vue/r/m/' + failure.id]) {
            assert.equal(await text(path), entry, path);
        }
    });

    await t.test('Both report routes serve Vue data and set the domain cookie', async () => {
        for (const prefix of prefixes) {
            const params = { ...query, type: 'URL' };
            const response = await request(prefix + 'r/t', params, 'GET', { headers: { Cookie: 'theme=default' } });
            assert.equal(response.status, 200, response.url);
            assert.match(response.headers.get('content-type') || '', /^application\/json/i);
            const cookie = response.headers.getSetCookie().find(value => value.startsWith('CAT_DOMAINS='));
            assert.match(cookie || '', /^CAT_DOMAINS=orders;/);
            assert.match(cookie, /; Path=\/cat(?:;|$)/i);
            const { rows } = await response.json();
            const row = rows.find(item => item.id === '/orders/{num}');
            assert.equal(row?.totalCount, 2, response.url);
            assert.equal(row.messageUrl, failure.id);
        }
    });

    async function expectLogin(path, params = {}, method = 'GET', options = {}) {
        const response = await request(path, params, method, options);
        assert.equal(response.status, 302, response.url);
        const location = new URL(response.headers.get('location'), response.url);
        const original = new URL(response.url);
        assert.equal(location.pathname, '/cat/mvc/vue/s/login');
        assert.equal(location.searchParams.get('rtnUrl'), original.pathname + original.search);
        return location.searchParams.get('rtnUrl');
    }

    await t.test('Both system routes require login before business changes and render permission errors', async () => {
        for (const prefix of prefixes) {
            const path = prefix + 's/business';
            await expectLogin(path, { op: 'addSubmit', domain }, 'POST');
            const data = await request(path, { op: 'vueData' });
            assert.equal(data.status, 401, data.url);
            const { loginUrl } = await data.json();
            assert.equal(new URL(loginUrl, data.url).searchParams.get('rtnUrl'), `/cat/${path}?op=vueData`);
            const error = await text(prefix + 's/permission', { op: 'error' });
            assert.match(error, /没有权限查看此页面/);
        }
    });

    function adminHeaders(prefix, target) {
        return loginHeaders(prefix, target, 'admin');
    }

    async function loginHeaders(prefix, target, account) {
        const signedIn = await login(prefix + 's/login', target, account);
        assert.equal(signedIn.status, 302, signedIn.url);
        assert.equal(signedIn.headers.get('location'), target);
        const token = signedIn.headers.getSetCookie().find(value => value.startsWith('ct='));
        assert.ok(token, 'Missing session cookie');
        return { Cookie: token.split(';')[0] };
    }

    await t.test('Login returns to the original business list with a working session', async () => {
        for (const prefix of prefixes) {
            const path = prefix + 's/business';
            const params = { op: 'list' };
            const target = await expectLogin(path, params);
            const headers = await adminHeaders(prefix, target);
            assert.ok((await text(path, params, headers)).includes('/cat/mvc/s/business?op=list'));
        }
    });

    await t.test('Both business configuration routes render metric, formula, tag and alert forms', async () => {
        for (const prefix of prefixes) {
            const path = prefix + 's/business';
            const headers = await adminHeaders(prefix, `/cat/${path}?op=list&domain=${domain}`);
            const form = op => text(path, { op, domain, key: 'paid' }, headers);
            assert.match(await form('add'), /name="businessItemConfig\.title"/);
            assert.match(await form('customAdd'), /name="customConfig\.pattern"/);
            assert.match(await form('tagConfig'), /name="content"/);
            assert.match(await form('alertRuleAdd'), /name="metricType" value="COUNT"/);
        }
    });

    await t.test('Business metric and formula changes reach the database, Vue configuration and both reports', async () => {
        const headers = await adminHeaders('mvc/', '/cat/mvc/s/business?op=list');
        const pattern = '${orders,paid,COUNT}';
        for (const prefix of prefixes) {
            const path = prefix + 's/business';
            const title = prefix ? '已支付订单' : '支付总数';
            async function submit(op, fields) {
                const response = await request(path, { op, domain, vue: true }, 'POST', {
                    headers, body: new URLSearchParams(fields)
                });
                assert.equal(response.status, 302, response.url);
                assert.equal(response.headers.get('location'),
                    `/cat/mvc/vue/s/config?op=businessList&domain=${domain}&opState=Success`);
            }
            await submit('addSubmit', {
                'businessItemConfig.id': 'paid', 'businessItemConfig.title': title, 'businessItemConfig.showCount': true
            });
            await submit('customAddSubmit', {
                'customConfig.id': 'paidCustom', 'customConfig.title': title + '公式', 'customConfig.pattern': pattern
            });
            const xml = sql("SELECT content FROM cat.t_business_config WHERE domain = 'orders' AND name = 'base'");
            assert.ok(xml.includes(`title="${title}"`));
            assert.ok(xml.includes(`title="${title}公式"`));
            assert.ok(xml.includes(`<pattern>${pattern}</pattern>`));

            const list = JSON.parse(await text(path, { op: 'vueData', domain }, headers));
            assert.equal(list.domain, domain);
            const metric = list.configs.find(item => item.id === 'paid');
            assert.equal(metric?.title, title);
            assert.equal(metric.showCount, true);
            assert.equal(list.customConfigs.find(item => item.id === 'paidCustom')?.title, title + '公式');
            const edit = { op: 'vueData', domain, vueAction: 'customAdd', key: 'paidCustom' };
            assert.equal(JSON.parse(await text(path, edit, headers)).customConfig.pattern, pattern);

            const report = prefix + 'r/business';
            const params = { name: domain, type: 'domain', timeRange: 1 };
            const html = await text(report, params);
            const data = JSON.parse(await text(report, { ...params, op: 'vueData' }));
            assert.equal(data.domain, domain);
            assert.equal(data.timeRange, 1);
            const charts = [
                [`${domain}:paid:COUNT`, title + '(次数)'],
                [`${domain}:paidCustom:AVG`, title + '公式(平均)']
            ];
            for (const [id, label] of charts) {
                assert.ok(html.includes(`id="${id}" class="metricGraph"`), id);
                const chart = data.lineCharts.find(item => item.id === id);
                assert.equal(chart?.title, label);
                assert.equal(chart.step, 60000);
            }
        }
    });

    await t.test('Both login routes serve Vue, keep the return URL on validation errors and clear the cookie on logout', async () => {
        const entry = await text('assets/vue/index.html');
        for (const prefix of prefixes) {
            const path = prefix + 's/login';
            const rtnUrl = `/cat/${prefix}s/config?op=projects&domain=orders`;
            assert.equal(await text(path, { rtnUrl }), entry, path);
            const invalid = await request(path, {}, 'POST', { body: new URLSearchParams({ rtnUrl }) });
            assert.equal(invalid.status, 302, invalid.url);
            const redirect = new URL(invalid.headers.get('location'), invalid.url);
            assert.equal(redirect.pathname, '/cat/mvc/vue/s/login');
            assert.equal(redirect.searchParams.get('error'), 'biz.login');
            assert.equal(redirect.searchParams.get('rtnUrl'), rtnUrl);
            assert.ok(!invalid.headers.getSetCookie().some(cookie => cookie.startsWith('ct=')));

            const headers = await adminHeaders(prefix, rtnUrl);
            const logout = await request(path, { op: 'logout' }, 'GET', { headers });
            assert.equal(logout.status, 302, logout.url);
            assert.equal(logout.headers.get('location'), '/cat/mvc/vue/s/config?op=projects');
            const cleared = logout.headers.getSetCookie().find(cookie => cookie.startsWith('ct='));
            assert.match(cleared || '', /; Max-Age=0(?:;|$)/i);
            assert.match(cleared, /; Path=\/(?:;|$)/i);
        }
    });

    await t.test('Both permission routes render user and resource forms and return Vue XML', async () => {
        for (const prefix of prefixes) {
            const path = prefix + 's/permission';
            const headers = await adminHeaders(prefix, `/cat/${path}?op=user`);
            for (const op of ['user', 'resource']) {
                const page = await request(path, { op }, 'GET', { headers });
                assert.equal(page.status, 200, page.url);
                assert.ok((await page.text()).includes(`action="/cat/mvc/s/permission?op=${op}"`), page.url);
                const data = await request(path, { op: 'vueData', vueAction: op }, 'GET', { headers });
                assert.equal(data.status, 200, data.url);
                const model = await data.json();
                assert.equal(model.actionName, op);
                assert.equal(model.contextPath, '/cat');
                assert.ok(model.content.includes(`<${op}-config`), data.url);
            }
            const error = await request(path, { op: 'error' }, 'POST', { headers });
            assert.equal(error.status, 200, error.url);
            assert.match(await error.text(), /没有权限查看此页面/);
        }
    });

    await t.test('Module roots resolve the Top report and enforce configuration permissions', async () => {
        for (const path of ['mvc', 'mvc/', 'mvc/health']) {
            assert.equal(JSON.parse(await text(path)).status, 'UP', path);
        }
        const target = await expectLogin('r');
        const headers = await adminHeaders('mvc/', target);
        for (const path of ['r', 'r/', 'mvc/r', 'mvc/r/']) {
            const page = await text(path, {}, path === 'r' ? headers : undefined);
            assert.ok(page.includes('/cat/mvc/r/top?op=history'), path);
        }
        for (const prefix of prefixes) {
            for (const path of ['s', 's/']) {
                await expectLogin(prefix + path);
                await expectLogin(prefix + path, { op: 'projects' }, 'POST');
            }
        }
    });

    await t.test('Both Home routes retain report filters across document links and serve the referenced images', async () => {
        const filters = { domain: 'orders & billing', ip, date, reportType: 'week' };
        for (const prefix of prefixes) {
            const path = prefix + 'r/home';
            const home = await text(path, filters);
            assert.ok(home.includes('CAT总体介绍'), path);
            assert.ok(home.includes('href="/cat/mvc/r/top?op=view&amp;domain=orders+%26+billing"'), path);
            const links = [...home.matchAll(/href="\/cat\/mvc\/r\/home\?([^"]*docName=[^"]*)"/g)]
                .map(([, query]) => Object.fromEntries(new URLSearchParams(query.replaceAll('&amp;', '&'))));
            for (const [docName, marker] of Object.entries({
                index: 'CAT总体介绍', release: '发布时间', plugin: 'Chrome扩展插件', browserMonitor: '前端JS告警'
            })) {
                const link = links.find(item => item.docName === docName && item.domain);
                assert.deepEqual(link, { ...filters, op: 'view', docName }, path);
                const page = await text(path, link);
                assert.ok(page.includes(marker), path + ' ' + docName);
                assert.ok(page.includes(`id="${docName}Button" class="active"`), docName);
                if (docName === 'plugin') assert.ok(page.includes('href="/cat/mvc/s/plugin/chrome"'));
                if (docName === 'browserMonitor') {
                    assert.ok(page.includes('Browser使用说明'), path);
                    assert.ok(page.includes('用户端监控文档'), path);
                }
            }
        }
        for (const asset of ['images/cat-chrome.png', 'images/userMonitor/userMonitor02.png', 'images/alert/frontendException.png']) {
            const image = await request(asset);
            assert.equal(image.status, 200, image.url);
            assert.equal(image.headers.get('content-type'), 'image/png');
            await image.body.cancel();
        }
    });

    await t.test('Home thread dumps keep normal navigation and unknown documents fall back to the index', async () => {
        for (const prefix of prefixes) {
            const path = prefix + 'r/home';
            const home = await text(path);
            assert.ok(home.includes('id="indexButton" class="active"'), path);
            assert.ok(home.includes('/cat/mvc/r/top?op=view&amp;domain=cat'), path);
            assert.ok(!home.includes('thread-dump-content'), path);
            const dump = await text(path, { domain, ip, date, op: 'threadDump', docName: 'unknown' });
            assert.ok(dump.includes('CAT总体介绍'), path);
            assert.ok(/Threads: [1-9]\d*<pre>/.test(dump), path);
            assert.ok(dump.includes(`/cat/mvc/r/t?op=view&domain=${domain}&ip=${ip}&date=${date}&reportType=day`), path);
            assert.ok(dump.includes('/cat/mvc/s/config?op=projects'), path);
        }
    });

    await t.test('Both Top routes show the failed order in HTML, rankings, health metrics and Vue', async () => {
        const minuteKey = timestamp(time).slice(0, 16);
        const label = minuteKey.slice(-5);
        const minute = Number(minuteKey.slice(-2));
        const params = { domain, ip, date, minute, count: 3, tops: 4, refresh: true, frequency: 13 };
        for (const prefix of prefixes) {
            const path = prefix + 'r/top';
            async function top(op) {
                const response = await request(path, { ...params, op });
                assert.equal(response.status, 200, response.url);
                assert.match(response.headers.get('content-type') || '', /^application\/json/i);
                return response.json();
            }
            const { error } = await top('api');
            assert.equal(error.minuteCount, params.count);
            assert.equal(error.itemSize, params.tops);
            const ranked = error.result[label]?.find(item => item.domain === domain);
            assert.equal(ranked?.value, 1);
            assert.equal(ranked.exceptions.OrderException, 1);

            const { metrics } = await top('health');
            assert.equal(metrics[minuteKey]?.exception, 1);
            assert.deepEqual(metrics[minuteKey].items.URL, { count: 2, fail: 1, sum: 40, avg: 20 });

            const dashboard = await top('vueData');
            assert.equal(dashboard.domain, domain);
            assert.equal(dashboard.ipAddress, ip);
            assert.equal(dashboard.date, date);
            assert.equal(dashboard.minute, minute);
            assert.equal(dashboard.refresh, true);
            assert.equal(dashboard.frequency, params.frequency);
            const group = dashboard.topResults.find(row => row.minute === label);
            const item = group?.items.find(entry => entry.domain === domain);
            assert.equal(item?.value, ranked.value);
            assert.match(item.errorInfo, /OrderException/);

            const page = await text(path, params);
            assert.ok(page.includes(`/cat/mvc/r/p?domain=${domain}&date=${date}`));
            assert.match(page, /OrderException/);
        }
    });

    const checkoutParams = { domain: 'checkout', date, ip };

    function reportRow(page, prefix) {
        const rows = page.match(/<tr\b[^>]*>.*?<\/tr>/gs) || [];
        const row = rows.map(row => row.replace(/<[^>]*>|&nbsp;/g, ' ').trim().replace(/\s+/g, ' '))
            .find(row => row.startsWith(prefix));
        assert.ok(row, `Missing report row for ${prefix}`);
        return row;
    }

    function reportLink(page, report, label) {
        const link = [...page.matchAll(/<a href="([^"]+)"[^>]*>([^<]+)<\/a>/g)]
            .find(([, href, text]) => href.startsWith(`/cat/mvc/r/${report}?`) && text.trim() === label);
        assert.ok(link, `Missing ${report} link for ${label}`);
        return Object.fromEntries(new URLSearchParams(link[1].split('?')[1].replaceAll('&amp;', '&')));
    }

    const cacheLink = (page, label) => reportLink(page, 'cache', label);

    await t.test('Both Cache routes combine Redis transactions with misses and filter the detail rows', async () => {
        for (const prefix of prefixes) {
            const path = prefix + 'r/cache';
            const page = await text(path, checkoutParams);
            assert.match(reportRow(page, 'Cache.Redis '), /^Cache\.Redis 2 1 50\.0000% 2\.0 /);
            const params = cacheLink(page, 'Cache.Redis');
            assert.deepEqual(params, { ...checkoutParams, type: 'Cache.Redis' });
            const detail = await text('mvc/r/cache', params);
            assert.match(reportRow(detail, 'cart '), /^cart 2 2 1 50\.0000% 2\.0 /);
            assert.deepEqual(cacheLink(detail, 'Total'), { ...params, sort: 'total', queryname: '' });
            assert.deepEqual(cacheLink(detail, 'All'), { domain: 'checkout', date, type: 'Cache.Redis', queryname: '' });
            const filtered = await text(path, { ...params, queryname: 'absent' });
            assert.doesNotMatch(filtered, /<tr class="right">/);
        }
    });

    await t.test('Both Matrix routes show the SQL and cache costs and link to the checkout trace', async () => {
        for (const prefix of prefixes) {
            const page = await text(prefix + 'r/matrix', checkoutParams);
            const row = reportRow(page, 'URL /checkout/confirm ');
            assert.match(row, /^URL \/checkout\/confirm 1 20\.0 /);
            assert.match(row, /1 1 1\.0 6 30\.0% L 2 2 2\.0 2 20\.0% L$/);
            assert.ok(page.includes(`/cat/mvc/r/m/${cart.id}?domain=checkout`));
            const trace = await text(`${prefix}r/m/${cart.id}`, { domain: 'checkout' });
            assert.match(trace, /cart:missed/);
            assert.match(trace, /readCart/);
        }
    });

    await t.test('Cache and Matrix preserve the historical interval and isolate projects with no data', async () => {
        const history = { op: 'history', domain: 'checkout', reportType: 'day', startDate: '20250201', endDate: '20250203' };
        for (const prefix of prefixes) {
            for (const report of ['cache', 'matrix']) {
                const path = prefix + 'r/' + report;
                const page = await text(path, history);
                assert.ok(page.includes('2025-02-01 00:00:00 to 2025-02-02 23:59:59'), path);
                assert.ok(page.includes('domain=checkout'), path);
                if (report === 'cache') {
                    assert.deepEqual(cacheLink(page, 'Total'), { ...history, date: history.startDate, ip: 'All', sort: 'total' });
                }
                assert.doesNotMatch(page, /Cache\.Redis|\/checkout\/confirm/);
                const empty = await text(path, { domain: 'empty-check', date });
                assert.ok(empty.includes('domain=empty-check'), path);
                assert.doesNotMatch(empty, /Cache\.Redis|\/checkout\/confirm/);
            }
        }
    });

    const crossParams = { domain: 'storefront', date: rpcDate, ip };

    await t.test('Both Cross routes drill down from project to host and method within the selected period', async () => {
        for (const prefix of prefixes) {
            const path = prefix + 'r/cross';
            const page = await text(path, crossParams);
            assert.match(reportRow(page, 'PigeonCall inventory '), / 2 1 50\.0000% 20\.00 /);
            const host = reportLink(page, 'cross', 'inventory');
            assert.deepEqual(host, { ...crossParams, op: 'host', project: 'inventory', reportType: 'day' });
            const remote = '10.0.0.8:8080';
            const method = reportLink(await text(path, host), 'cross', remote);
            assert.deepEqual(method, { ...host, op: 'method', remote });
            const detail = await text(path, method);
            assert.match(reportRow(detail, `PigeonCall ${remote} Inventory.reserve `), / 2 1 50\.0000% 20\.00 /);
            assert.doesNotMatch(await text(path, { ...method, queryName: 'absent' }), /Inventory\.reserve/);
            for (const op of ['history', 'historyHost', 'historyMethod']) {
                const history = await text(path, { ...method, op, date: '20250201', startDate: '20250201', endDate: '20250203' });
                assert.ok(history.includes('2025-02-01 00:00:00 to 2025-02-02 23:59:59'), op);
                assert.doesNotMatch(history, /Inventory\.reserve/);
            }
        }
    });

    await t.test('Cross method searches in HTML and Vue respect the selected caller host', async () => {
        for (const prefix of prefixes) {
            const path = prefix + 'r/cross';
            const vue = async params => JSON.parse(await text(path, { ...crossParams, op: 'vueData', ...params }));
            const project = (await vue({})).callProjects.find(item => item.projectName === 'inventory');
            assert.deepEqual([project.totalCount, project.failureCount, project.avg], [2, 1, 20]);
            const service = await vue({ domain: 'inventory', ip: 'All' });
            assert.equal(service.callerProjects.storefront.totalCount, 3);
            const search = { vueAction: 'query', method: 'reserve' };
            for (const [host, total, failures, avg] of [[ip, 2, 1, 20], ['127.0.0.2', 1, 0, 50], ['All', 3, 1, 30]]) {
                const { queryItems } = await vue({ ...search, ip: host });
                assert.equal(queryItems.length, 1);
                const item = queryItems[0];
                assert.deepEqual([item.domain, item.ip, item.method], ['inventory', '10.0.0.8', 'Inventory.reserve']);
                assert.deepEqual([item.totalCount, item.failureCount, item.avg], [total, failures, avg], host);
            }
            assert.deepEqual((await vue({ ...search, method: 'absent' })).queryItems, []);
            const result = await text(path, { ...crossParams, op: 'query', method: search.method });
            assert.equal(reportRow(result, 'Pigeon.Server '), 'Pigeon.Server inventory 10.0.0.8 Inventory.reserve 2 1 50.0000% 20.00');
            assert.equal(reportLink(result, 'cross', 'All').method, search.method);
        }
    });

    await t.test('Both Dependency routes show caller and service series and render empty topology views', async () => {
        const minute = Math.floor(rpcTime / 60000) % 60;
        for (const prefix of prefixes) {
            const path = prefix + 'r/dependency';
            for (const [source, target, type] of [['storefront', 'inventory', 'PigeonCall'], ['inventory', 'storefront', 'PigeonService']]) {
                const page = await text(path, { domain: source, date: rpcDate, minute });
                assert.equal(reportRow(page, type), type);
                const metrics = {};
                for (const [, data] of page.matchAll(/graphLineChart\(document\.getElementById\('[^']+'\), (\{.*?\})\);/g)) {
                    const chart = JSON.parse(data);
                    const index = chart.subTitles.indexOf(target);
                    if (index >= 0) metrics[chart.title] = chart.valueObjects[index][minute];
                }
                assert.deepEqual(metrics, { TotalCount: 3, ErrorCount: 1, Avg: 30 }, source);
            }
            const empty = { domain: 'empty-check', date: '2025020112', minute: 15 };
            assert.doesNotMatch(await text(path, empty), /PigeonCall|PigeonService/);
            for (const op of ['dependencyGraph', 'dashboard']) {
                const page = await text(path, { ...empty, op });
                assert.ok(page.includes(`op=${op}&domain=empty-check&date=${empty.date}&minute=15&`));
                const graph = JSON.parse(page.match(/var data\s*=\s*(\{.*?\})\s*;/s)[1]);
                if (op === 'dependencyGraph') assert.deepEqual(graph, { id: empty.domain, type: 'project', status: 1 });
                else assert.deepEqual(graph, { productLines: {}, edges: [] });
            }
        }
    });

    const historyRange = { date: '20250201', startDate: '20250201', endDate: '20250203', reportType: 'day' };
    const historyPeriod = '2025-02-01 00:00:00 to 2025-02-02 23:59:59';
    const hosts = [ip, '127.0.0.2'];

    const reports = [
        { route: 't', type: 'URL', name: '/orders/{num}', failures: 1 },
        { route: 'e', type: 'Cache', name: 'lookup', failures: 0 }
    ];

    await t.test('Transaction and Event keep group totals and failure samples when drilling down and sorting', async () => {
        for (const prefix of prefixes) {
            for (const { route, type, name, failures } of reports) {
                const path = `${prefix}r/${route}`;
                const params = { domain, date, ip: 'All', op: 'groupReport', group: 'primary' };
                const link = reportLink(await text(path, params), route, type);
                assert.equal(link.op, params.op);
                assert.equal(link.group, params.group);
                const page = await text(path, link);
                const detailRow = reportRow(page, `[:: show ::] ${name} `);
                assert.ok(detailRow.includes(`${name} 2 ${failures} `), detailRow);
                const sorted = reportLink(page, route, 'Total');
                assert.equal(sorted.group, params.group);
                assert.equal(sorted.op, params.op);
                const data = JSON.parse(await text(path, { ...sorted, op: 'vueData', vueAction: sorted.op }));
                assert.deepEqual(data.ips, [ip]);
                const detail = data.rows.find(row => row.id === name);
                assert.deepEqual([detail.totalCount, detail.failCount], [2, failures]);
                if (route === 't') {
                    assert.equal(detail.avg, 20);
                    assert.equal(detail.messageUrl, failure.id);
                    assert.ok(page.includes(`/cat/mvc/r/m/${failure.id}?`));
                }
                const secondary = JSON.parse(await text(path, {
                    ...params, type, group: 'secondary', op: 'vueData', vueAction: params.op
                }));
                assert.deepEqual(secondary.ips, [hosts[1]]);
                assert.equal(secondary.rows.find(row => row.id === name).totalCount, 1);
            }
            const error = { domain, date, ip: 'All', type: 'Exception', group: 'primary', op: 'groupReport' };
            const page = await text(prefix + 'r/e', error);
            assert.ok(page.includes(`/cat/mvc/r/m/${failure.id}?`));
            assert.match(reportRow(page, '[:: show ::] OrderException '), /OrderException 1 1 /);
        }
    });

    await t.test('Hourly graphs count only the selected hosts in HTML distributions and Vue minute series', async () => {
        const minute = Math.floor(time / 60000) % 60;
        for (const prefix of prefixes) {
            for (const { route, type, name, failures } of reports) {
                const path = `${prefix}r/${route}`;
                const params = { domain, date, ip: 'All', type, name };
                const groups = [['primary', [ip], 2, 20], ['secondary', [hosts[1]], 1, 50], ['', hosts, 3, 30]];
                for (const [group, expected, count, avg] of groups) {
                    const op = group ? 'groupGraphs' : 'graphs';
                    const page = await text(path, { ...params, group, op });
                    assert.match(page, /id="distributionChartMeta"/);
                    assert.deepEqual(hosts.filter(host => page.includes(host)), expected);
                    const graph = JSON.parse(await text(path, { ...params, group, op: 'vueGraphData', vueAction: op }));
                    assert.deepEqual(graph.distributionDetails.map(row => row.ip).sort(), expected);
                    assert.equal(JSON.parse(graph.hitTrend).values[0][minute], count);
                    const errors = JSON.parse(graph.errorTrend || graph.failureTrend);
                    assert.equal(errors.values[0][minute], group === 'secondary' ? 0 : failures);
                    if (route === 't') {
                        assert.equal(JSON.parse(graph.responseTrend).values[0][minute], avg);
                    }
                }
            }
        }
    });

    await t.test('Transaction and Event preserve custom history dates in group links and empty trends', async () => {
        for (const prefix of prefixes) {
            for (const { route, type } of reports) {
                const path = `${prefix}r/${route}`;
                for (const group of ['', 'primary']) {
                    const op = group ? 'historyGroupReport' : 'history';
                    const params = { ...historyRange, domain, ip: 'All', type, group, op };
                    const page = await text(path, params);
                    assert.ok(page.includes(historyPeriod));
                    const link = reportLink(page, route, '[:: show ::]');
                    assert.equal(link.op, group ? 'historyGroupGraph' : 'historyGraph');
                    assert.equal(link.group || '', group);
                    assert.equal(link.startDate, historyRange.startDate);
                    assert.equal(link.endDate, historyRange.endDate);
                    assert.match(await text(path, link), /id="hitTrendMeta"/);
                    const graph = JSON.parse(await text(path, { ...link, op: 'vueGraphData', vueAction: link.op }));
                    const hits = JSON.parse(graph.hitTrend);
                    assert.equal(hits.start, '2025/02/01 00:00');
                    assert.equal(hits.size, 2880);
                    assert.deepEqual(hits.values, [[]]);
                }
            }
        }
    });

    await t.test('Heartbeat HTML and Vue show the selected host and HTTP thread count at the sample minute', async () => {
        const minute = Math.floor(time / 60000) % 60;
        for (const prefix of prefixes) {
            const path = prefix + 'r/h';
            for (const [host, index, count] of [['All', 0, 12], [hosts[1], 1, 35]]) {
                const params = { domain: 'fulfillment', date, ip: host };
                const report = JSON.parse(await text(path, { ...params, op: 'vueData' }));
                assert.deepEqual(report.ips, hosts);
                assert.equal(report.realIp, hosts[index]);
                const user = `worker-${index + 1}`;
                assert.equal(report.staticInfo.find(item => item.name === 'system.user.name').value, user);
                const group = report.extensionGroups.find(item => item.name === 'FrameworkThread');
                const chart = group.charts.find(item => item.key === 'HttpThread');
                assert.equal(chart.values.length, 60);
                assert.equal(chart.values[minute], count);
                const page = await text(path, params);
                assert.ok(page.includes(user));
                assert.ok(page.includes(`id="HttpThread${minute}"`));
            }
        }
    });

    await t.test('Heartbeat history and extension frames keep empty intervals separate from live samples', async () => {
        const params = { ...historyRange, domain: 'fulfillment', ip };
        for (const prefix of prefixes) {
            const path = prefix + 'r/h';
            const page = await text(path, { ...params, op: 'history' });
            assert.ok(page.includes(historyPeriod));
            const report = JSON.parse(await text(path, { ...params, op: 'vueData', vueAction: 'history' }));
            assert.equal(report.historyMode, true);
            assert.equal(`${report.reportStart} to ${report.reportEnd}`, historyPeriod);
            assert.deepEqual(report.extensionGroups, []);
            assert.deepEqual(report.staticInfo, []);
            const frame = await text(path, { ...params, op: 'historyPart', type: 'extension', extensionType: 'FrameworkThread' });
            assert.match(frame, /var extensionHistoryGraphs = \[\];/);
            assert.match(frame, /var count = 0;/);
        }
    });

    await t.test('State lists both heartbeat hosts and exposes minute charts for the reporting domain', async () => {
        const params = { domain: 'cat', date, ip: 'All' };
        const key = 'fulfillment:total';
        for (const prefix of prefixes) {
            const path = prefix + 'r/state';
            const report = JSON.parse(await text(path, { ...params, op: 'vueData' }));
            const project = report.processDomains.find(item => item.name === 'fulfillment');
            assert.equal(project.machineCount, 2);
            assert.deepEqual(project.ips.toSorted(), hosts);
            assert.ok(project.total >= 2);
            assert.equal(project.totalLoss, 0);
            const page = await text(path, params);
            assert.ok(page.includes(`op=graph&ip=All&date=${date}&key=${key}`));
            const graph = await text(path, { ...params, op: 'graph', key });
            assert.match(graph, /id="distributionMeta"/);
            const data = JSON.parse(await text(path, { ...params, op: 'vueGraphData', vueAction: 'graph', key }));
            const series = JSON.parse(data.graph);
            assert.deepEqual([series.title, series.size, series.step], [key, 60, 60000]);
            assert.equal(series.valueObjects[0].length, 60);
            assert.ok(series.valueObjects[0].some(value => value > 0));
            assert.ok(report.ips.length > 0);
            const single = await text(path, { ...params, op: 'graph', ip: report.ips[0], key });
            assert.match(single, /id="trendMeta"/);
            assert.doesNotMatch(single, /id="distributionMeta"/);
        }
    });

    await t.test('State history chart sizes match hourly and daily points in both HTML and Vue', async () => {
        const params = { ...historyRange, domain: 'cat', ip: 'All' };
        for (const prefix of prefixes) {
            const path = prefix + 'r/state';
            const page = await text(path, { ...params, op: 'history' });
            assert.ok(page.includes(historyPeriod));
            assert.ok(page.includes('startDate=20250201&endDate=20250203&key=total'));
            const report = JSON.parse(await text(path, { ...params, op: 'vueData', vueAction: 'history' }));
            assert.equal(report.historyMode, true);
            assert.deepEqual(report.processDomains, []);
            assert.equal(report.metrics.find(item => item.key === 'total').value, 0);
            for (const [endDate, step, size] of [['20250203', 24 * hour, 2], ['20250202', hour, 24]]) {
                const selection = { ...params, endDate, key: 'total' };
                const html = await text(path, { ...selection, op: 'historyGraph' });
                const data = JSON.parse(await text(path, { ...selection, op: 'vueGraphData', vueAction: 'historyGraph' }));
                const series = JSON.parse(data.graph);
                assert.deepEqual(JSON.parse(html.match(/id="trendMeta">([^<]+)</)[1]), series);
                assert.deepEqual([series.title, series.start, series.step], ['total', '2025/02/01 00:00', step]);
                assert.equal(series.values[0].length, size);
                assert.equal(series.size, size);
                assert.deepEqual(JSON.parse(data.pieChart).items, []);
            }
        }
    });

    const recordWindow = { op: 'view', domain, startTime: '2025-02-01 10:00', endTime: '2025-02-01 10:05' };

    async function insertRecord(path, fields, method = 'GET') {
        const params = { op: 'insert', ...fields };
        const response = method === 'GET' ? await request(path, params)
            : await request(path, {}, 'POST', { body: new URLSearchParams(params) });
        assert.equal(response.status, 200, response.url);
        return response.json();
    }

    await t.test('Both Alteration routes persist changes and filter details by host, project, time and type', async () => {
        const change = { domain, type: 'workflow', hostname: 'host-a', user: 'qa', alterationDate: '2025-02-01 10:04:17',
            title: '发布订单', content: '部署完成' };
        assert.deepEqual(await insertRecord('r/alteration', change), { status: 200 });
        const link = 'https://example.org/release/2';
        assert.deepEqual(await insertRecord('mvc/r/alteration', { ...change, type: 'lazyman', hostname: 'host-b',
            title: '更新配置', content: '配置已生效', url: encodeURIComponent(link) }, 'POST'), { status: 200 });
        for (const prefix of prefixes) {
            const path = prefix + 'r/alteration';
            assert.deepEqual(await insertRecord(path, { ...change, hostname: '' }), { status: 500, errorMessage: 'lack args' });
            const page = await text(path, { ...recordWindow, altType: 'workflow,lazyman,' });
            assert.ok(page.includes('变更时间：02-01 10:04'));
            assert.ok(page.includes('变更类型：workflow'));
            assert.ok(page.includes('<span class="text-primary">发布订单</span>'));
            assert.ok(page.includes(`href="${link}">更新配置</a>`));
            for (const filter of [{ hostname: 'host-a' }, { type: 'workflow' }, { altType: 'puppet,workflow,' }]) {
                const selected = await text(path, { ...recordWindow, ...filter });
                assert.match(selected, /部署完成/);
                assert.doesNotMatch(selected, /配置已生效/);
            }
            for (const filter of [{ domain: 'billing' }, { endTime: '2025-02-01 10:04' }]) {
                assert.match(await text(path, { ...recordWindow, ...filter }), /没有变更信息/);
            }
        }
        assert.deepEqual(sql(`SELECT hostname, type, change_time, title, url FROM cat.t_alteration
            WHERE domain = 'orders' ORDER BY hostname`).trim().split(/\r?\n/), [
            'host-a\tworkflow\t2025-02-01 10:04:17\t发布订单\t', `host-b\tlazyman\t2025-02-01 10:04:17\t更新配置\t${link}`
        ]);
    });

    await t.test('Both Alert routes persist records and filter the minute details by project, time and category', async () => {
        const alert = { domain, alertTime: '2025-02-01 10:04', metric: 'cpu', content: '负载过高' };
        assert.deepEqual(await insertRecord('r/alert', alert), { status: 200 });
        assert.deepEqual(await insertRecord('mvc/r/alert', { ...alert, category: 'business', level: 'error',
            metric: 'order-rate', content: '订单量下降' }, 'POST'), { status: 200 });
        for (const prefix of prefixes) {
            const path = prefix + 'r/alert';
            assert.deepEqual(await insertRecord(path, { ...alert, domain: '' }), { status: 500, errorMessage: 'lack domain' });
            const page = await text(path, recordWindow);
            assert.ok(page.includes('告警时间：02-01 10:04'));
            assert.ok(page.includes('告警类型：zabbix'));
            assert.match(page, /<td>warning<\/td>\s*<td><span class="text-primary">cpu<\/span><br>负载过高/);
            const selected = await text(path, { ...recordWindow, alertType: 'system,business,' });
            assert.match(selected, /<td>error<\/td>\s*<td><span class="text-primary">order-rate<\/span><br>订单量下降/);
            assert.doesNotMatch(selected, /负载过高/);
            for (const filter of [{ domain: 'billing' }, { startTime: '2025-02-01 10:05' }, { alertType: 'system' }]) {
                assert.match(await text(path, { ...recordWindow, ...filter }), /没有告警信息/);
            }
        }
        assert.deepEqual(sql(`SELECT domain, category, type, metric FROM cat.t_alert
            WHERE alert_time = '2025-02-01 10:04:00' ORDER BY metric`).trim().split(/\r?\n/), [
            'orders\tzabbix\twarning\tcpu', 'orders\tbusiness\terror\torder-rate'
        ]);
    });

    await t.test('Statistics renders hourly, daily and historical reports through both routes', async () => {
        const reports = [
            ['service', 'historyService', 'Server(Domain)'],
            ['utilization', 'historyUtilization', '单机QPS'],
            ['heavy', 'historyHeavy', '数据库最多【Service】']
        ];
        for (const prefix of prefixes) {
            const path = prefix + 'r/statistics';
            for (const [op, history, label] of reports) {
                const hourly = await text(path, { domain, date: '2025020110', op });
                assert.ok(hourly.includes('2025-02-01 10:00:00 to 2025-02-01 11:00:00'), op);
                assert.ok(hourly.includes(label) && hourly.includes(`/cat/mvc/r/statistics?op=${history}&domain=orders`), op);
                const page = await text(path, { domain, ...historyRange, op: history });
                assert.ok(page.includes(historyPeriod) && page.includes(label), history);
                if (op === 'service') {
                    const sorted = reportLink(page, 'statistics', 'Failure');
                    assert.equal(sorted.sort, 'failure');
                    assert.ok((await text(path, sorted)).includes(historyPeriod));
                }
            }
            const client = await text(path, { op: 'client', day: '2025-02-01' });
            assert.ok(client.includes('value="2025-02-01"') && client.includes('超时时间'));
            const jar = await text(path, { op: 'jar', date: '2025020110' });
            assert.ok(jar.includes('cat-client') && jar.includes('cat-core'));
        }
    });

    await t.test('Statistics summary POST renders the selected project changes with timestamps', async () => {
        const change = { type: 'workflow', domain: 'delivery', title: '更新配送', content: '完成', user: 'qa',
            hostname: 'delivery-a', alterationDate: '2025-02-01 10:02:11' };
        assert.deepEqual(await insertRecord('r/alteration', change), { status: 200 });
        for (const prefix of prefixes) {
            const path = prefix + 'r/statistics';
            const form = await text(path, { op: 'summary' });
            assert.ok(form.includes('action="/cat/mvc/r/statistics?op=summary"'));
            const response = await request(path, { op: 'summary' }, 'POST', {
                body: new URLSearchParams({ summarydomain: change.domain, summarytime: '2025-02-01 10:05' })
            });
            assert.equal(response.status, 200);
            const page = await response.text();
            assert.equal(reportRow(page, 'workflow'), 'workflow 更新配送 delivery-a 2025-02-01 10:02:11');
            assert.doesNotMatch(page, /FreeMarker template error|发布订单/);
        }
    });

    const storage = { domain: 'storeapp', id: 'shop', type: 'SQL', date, ip: 'All' };

    await t.test('Storage keeps the selected SQL operation in hourly rows and all four minute charts', async () => {
        const minute = Math.floor(time / 60000) % 60;
        for (const prefix of prefixes) {
            const path = prefix + 'r/storage';
            const rowLabel = '[:: show ::] storeapp';
            const defaults = await text(path, { ...storage, op: 'view' });
            assert.equal(reportRow(defaults, rowLabel), `${rowLabel} 1 0 4.0 0 1 0 20.0 1`);
            const all = await text(path, { ...storage, operations: '' });
            assert.equal(reportRow(all, rowLabel), `${rowLabel} 1 0 8.0 0 1 0 4.0 0 1 0 20.0 1`);
            const selected = { ...storage, operations: 'update', ip: '10.1.2.3' };
            const page = await text(path, selected);
            assert.equal(reportRow(page, rowLabel), `${rowLabel} 1 0 20.0 1`);
            assert.ok(page.includes('project=storeapp&operations=update'));
            const charts = await text(path, { ...selected, op: 'hourlyGraph', project: 'storeapp' });
            const values = { countTrend: 1, errorTrend: 1, avgTrend: 20, longTrend: 0 };
            for (const [name, value] of Object.entries(values)) {
                const data = charts.match(new RegExp(`id="${name}"[^>]*data-chart="([^"]+)"`));
                assert.ok(data, name);
                const series = JSON.parse(data[1].replace(/&(?:quot|#0*34);/g, '"'));
                assert.deepEqual(series.subTitles, ['update']);
                assert.equal(series.step, 60000);
                assert.equal(series.valueObjects[0].length, 60);
                assert.equal(series.valueObjects[0][minute], value, name);
            }
            assert.doesNotMatch(charts, /id="piechart"/);
            const aggregate = await text(path, { ...storage, op: 'hourlyGraph', project: 'All' });
            assert.match(aggregate, /id="piechart"/);
        }
    });

    await t.test('Storage history keeps the custom date range and SQL operations when sorting', async () => {
        for (const prefix of prefixes) {
            const path = prefix + 'r/storage';
            const page = await text(path, { ...storage, ...historyRange, op: 'history', operations: 'select;update' });
            assert.ok(page.includes(historyPeriod));
            assert.doesNotMatch(page, /class="storage_graph_link"/);
            const sorted = reportLink(page, 'storage', 'Domain');
            assert.equal(sorted.operations, 'select;update');
            assert.equal(sorted.id, 'shop');
            assert.equal(sorted.sort, 'domain');
            assert.ok((await text(path, sorted)).includes(historyPeriod));
        }
    });

    await t.test('Storage dashboard limits SQL changes and alerts to the selected minutes', async () => {
        assert.deepEqual(await insertRecord('r/alteration', { type: 'SQL', domain: 'shop', hostname: 'db-a',
            ip: '10.1.2.3', alterationDate: '2025-02-01 10:02:11', title: '订单变更', content: '新增索引' }), { status: 200 });
        assert.deepEqual(await insertRecord('r/alert', { domain: 'shop', category: 'SQL', metric: '10.1.2.3;select;avg',
            alertTime: '2025-02-01 10:04', content: '响应慢' }), { status: 200 });
        const params = { op: 'dashboard', type: 'SQL', date: '2025020110', minute: 5, count: 5 };
        for (const prefix of prefixes) {
            const path = prefix + 'r/storage';
            const page = await text(path, params);
            assert.equal(reportRow(page, '10:02:11'), '10:02:11 shop db-a 10.1.2.3 订单变更 新增索引');
            assert.ok(page.includes('id="dialog-message-shop-10-03"'));
            assert.equal(reportRow(page, '10.1.2.3'), '10.1.2.3 select 响应时间 响应慢');
            assert.doesNotMatch(page, /发布订单|订单量下降/);
            const later = await text(path, { ...params, minute: 10 });
            assert.doesNotMatch(later, /订单变更|响应慢/);
            assert.equal(later.match(/数据库访问正常/g)?.length, 5);
        }
    });

    await t.test('Both Overload routes resolve all four report tables within the selected period', async () => {
        const periods = ['hourly', 'daily', 'weekly', 'monthly'];
        const sample = '2025-02-01 10:00';
        for (const [index, period] of periods.entries()) {
            const type = index + 1;
            sql(`INSERT INTO cat.t_${period}_report (name, domain, ip, period)
                 VALUES ('capacity-${period}', 'orders', '127.0.0.${type}', '${sample}');
                 INSERT INTO cat.t_overload (report_id, report_type, report_size, period)
                 VALUES (LAST_INSERT_ID(), ${type}, ${type + 0.5}, '${sample}');`);
        }
        for (const prefix of prefixes) {
            const path = prefix + 'r/overload';
            const page = await text(path, { startTime: sample, endTime: sample, showDaily: false });
            assert.ok(page.includes('id="dailyStatus" value="false"'));
            assert.ok(page.includes('id="hourlyStatus" value="true"'));
            const rows = [...page.matchAll(/<tr class="reportType(\d)">(.*?)<\/tr>/gs)];
            assert.equal(rows.length, periods.length);
            for (const [index, period] of periods.entries()) {
                const type = index + 1;
                const [, reportType, row] = rows[index];
                assert.equal(Number(reportType), type);
                const cells = [...row.matchAll(/<td>(.*?)<\/td>/gs)].map(match => match[1].trim());
                assert.deepEqual(cells.slice(2, 5), [`capacity-${period}`, domain, `127.0.0.${type}`]);
                assert.equal(cells[6], String(type + 0.5));
            }
            const outside = await text(path, { startTime: '2025-02-01 10:01', endTime: '2025-02-01 11:00' });
            assert.doesNotMatch(outside, /<tr class="reportType\d">/);
        }
    });

    await t.test('Both configuration endpoints send anonymous GET and POST requests back through login', async () => {
        const params = { op: 'projects', domain: '订单 + & /', page: '2' };
        for (const prefix of prefixes) {
            await expectLogin(prefix + 's/config', { op: 'projects' });
            for (const method of ['GET', 'POST']) {
                await expectLogin(prefix + 's/config', params, method);
            }
            await expectLogin(prefix + 's/config', { op: 'updateSubmit', 'project.domain': 'anonymous-project' }, 'POST');
        }
        const response = await request('mvc/s/config', { op: 'vueData', vueAction: 'projects' });
        assert.equal(response.status, 401);
        assert.ok((await response.json()).loginUrl.includes('/cat/mvc/vue/s/login'));
        assert.equal(sql("SELECT COUNT(*) FROM cat.t_project WHERE domain='anonymous-project'").trim(), '0');
    });

    async function configData(path, headers, vueAction, params = {}) {
        const data = JSON.parse(await text(path, { op: 'vueData', vueAction, ...params }, headers));
        assert.equal(data.actionName, vueAction, path);
        assert.equal(data.contextPath, '/cat', path);
        return data;
    }

    async function submitConfig(path, headers, op, fields, success = true) {
        const body = new URLSearchParams(fields);
        const response = await request(path, { op, vue: true }, 'POST', { headers, body });
        assert.equal(response.status, 302, response.url);
        const target = new URL(response.headers.get('location'), response.url);
        assert.equal(target.pathname, '/cat/mvc/vue/s/config');
        assert.equal(target.searchParams.get('op'), op);
        assert.equal(target.searchParams.get('opState'), String(success));
        return target.searchParams.get('domain');
    }

    await t.test('All 32 configuration views render through both routes and load Vue data without recording changes', async () => {
        const views = [
            'projects', 'projectAdd', 'domainGroupConfigs', 'domainGroupConfigUpdate', 'routerConfigUpdate',
            'serverConfigUpdate', 'serverFilterConfigUpdate', 'alertSenderConfigUpdate', 'storageGroupConfigUpdate',
            'allReportConfig', 'sampleConfigUpdate', 'reportReloadConfigUpdate', 'topoGraphFormatUpdate',
            'topologyGraphNodeConfigList', 'topologyGraphNodeConfigAdd', 'topologyGraphEdgeConfigList',
            'topologyGraphEdgeConfigAdd', 'exception', 'exceptionThresholdUpdate', 'exceptionThresholdAdd',
            'exceptionExcludeAdd', 'heartbeatRuleConfigList', 'heartbeatRuleUpdate', 'displayPolicy',
            'storageRule', 'storageRuleUpdate', 'transactionRule', 'transactionRuleUpdate', 'eventRule',
            'eventRuleUpdate', 'alertDefaultReceivers', 'alertPolicy'
        ];
        const headers = await adminHeaders('mvc/', '/cat/mvc/s/config?op=projects');
        for (const prefix of prefixes) {
            const path = prefix + 's/config';
            for (const op of views) {
                const page = await text(path, { op }, headers);
                assert.ok(page.includes('/cat/mvc/s/config'), path + ' ' + op);
                await configData(path, headers, op);
            }
            const unsupported = await request(path, { op: 'unknownConfig' }, 'GET', { headers });
            assert.equal(unsupported.status, 405);
        }
        assert.equal(sql('SELECT COUNT(*) FROM cat.t_config_modification').trim(), '0');
    });

    await t.test('Configuration project writes keep their result and Vue reloads never repeat a mutation', async () => {
        const name = 'config-regression';
        const headers = await adminHeaders('', '/cat/s/config?op=projectAdd');
        const projectRows = () => sql("SELECT id, owner FROM cat.t_project WHERE domain='config-regression'").trim();
        let id;
        for (const prefix of prefixes) {
            const path = prefix + 's/config';
            const owner = prefix ? '订单团队' : 'platform';
            const fields = { 'project.domain': name, 'project.owner': owner };
            if (id) fields['project.id'] = id;
            assert.equal(await submitConfig(path, headers, 'updateSubmit', fields), name);
            id ??= Number(projectRows().split('\t')[0]);
            assert.ok(id > 0);
            const saved = await configData(path, headers, 'updateSubmit', { domain: name, opState: true });
            assert.equal(String(saved.opState), 'true');
            assert.equal(saved.project.owner, owner);
            await configData(path, headers, 'projectDelete', { projectId: id, domain: name });
            assert.equal(projectRows(), `${id}\t${owner}`);
        }
        await submitConfig('s/config', headers, 'projectDelete', { projectId: id, domain: name });
        assert.equal(projectRows(), '');
        const projects = await configData('mvc/s/config', headers, 'projects');
        assert.ok(!projects.projects.some(item => item.domain === name));
        const operations = sql(`SELECT action_name FROM cat.t_config_modification
            WHERE account_name='admin' AND user_name='admin' ORDER BY id`).trim().split(/\r?\n/);
        assert.deepEqual(operations, ['updateSubmit', 'updateSubmit', 'projectDelete']);
    });

    for (const [op, key] of [['routerConfigUpdate', 'routerConfig'], ['serverConfigUpdate', 'server-config']]) {
        await t.test(`${op} persists XML on both routes, rejects invalid changes and leaves Vue reads side-effect free`, async () => {
            const headers = await adminHeaders('mvc/', '/cat/mvc/s/config?op=' + op);
            const stored = () => sql(`SELECT content FROM cat.t_config WHERE name='${key}'`).trim();
            const original = (await configData('mvc/s/config', headers, op)).content;
            const marker = 'config-regression';
            const changed = op === 'routerConfigUpdate'
                ? original.replace('title="default-group"', `title="${marker}"`)
                : original.replace('<properties>', `<properties><property name="${marker}" value="true"/>`);
            assert.ok(changed.includes(marker));
            for (const prefix of prefixes) {
                const path = prefix + 's/config';
                const content = prefix ? original : changed;
                const expected = !prefix;
                await submitConfig(path, headers, op, { domain, content });
                assert.equal(stored().includes(marker), expected);
                const html = await text(path, { op }, headers);
                assert.equal(html.includes(marker), expected);
                const data = await configData(path, headers, op, { content: prefix ? changed : original });
                assert.equal(data.content.includes(marker), expected);
                const before = stored();
                await submitConfig(path, headers, op, { content: '<invalid' }, false);
                assert.equal(stored(), before);
                assert.equal((await configData(path, headers, op)).content, data.content);
            }
            const records = sql(`SELECT argument FROM cat.t_config_modification WHERE action_name='${op}' ORDER BY id`);
            assert.ok(!records.includes('<server-config') && !records.includes('<router-config'));
            assert.deepEqual(records.trim().split(/\r?\n/).map(row => JSON.parse(row).opState), [true, false, true, false]);
        });
    }

    await t.test('Both plugin pages link to working Chrome downloads and server mappings', async () => {
        for (const prefix of prefixes) {
            const path = prefix + 's/plugin';
            const page = await text(path);
            for (const suffix of ['', '?source=true', '?mapping=true']) {
                assert.ok(page.includes(`href="/cat/mvc/s/plugin/chrome${suffix}"`), path + suffix);
            }
            assert.ok(page.includes('href="/cat/s/plugin/chrome"'), path);
            const chrome = path + '/chrome';
            const extension = await request(chrome);
            assert.equal(extension.status, 200, extension.url);
            assert.match(extension.headers.get('content-disposition') || '', /filename=cat\.crx$/);
            assert.equal(Buffer.from(await extension.arrayBuffer()).toString('ascii', 0, 4), 'Cr24');
            const source = await request(chrome, { source: true });
            assert.equal(source.status, 200, source.url);
            assert.match(source.headers.get('content-disposition') || '', /filename=cat\.zip$/);
            const zip = Buffer.from(await source.arrayBuffer());
            assert.equal(zip.readUInt32LE(0), 0x04034b50);
            for (const file of ['manifest.json', 'cat.js', 'cat.png']) assert.ok(zip.includes(file), file);
            const mapping = JSON.parse(await text(chrome, { mapping: true }));
            assert.equal(mapping['10.1.6.37:8080'], 'cat.dianpingoa.com');
            assert.equal(mapping['192.168.7.70:8080'], 'cat.qa.dianpingoa.com');
            assert.equal((await request(path, { op: 'doc', file: 'missing.pdf' })).status, 404);
            assert.equal((await request(path, { op: 'doc', file: 'readme.txt' })).status, 400);
        }
    });

    await t.test('Project updates keep the same database ID, domain list and Vue configuration', async () => {
        const name = 'regression-project';
        const headers = await adminHeaders('mvc/', '/cat/mvc/s/config?op=projects');
        let projectId;
        for (const prefix of prefixes) {
            const path = prefix + 's/project';
            const owner = prefix ? '订单团队' : 'platform';
            const params = { op: 'projectUpdate', 'project.domain': name, 'project.owner': owner, 'project.level': 2 };
            if (!prefix) params['project.cmdbDomain'] = 'regression-cmdb';
            const response = await request(path, params, 'GET', { headers });
            assert.equal(response.status, 200, response.url);
            assert.deepEqual(await response.json(), { status: 200, info: 'success' });
            const record = sql("SELECT id, owner, cmdb_domain FROM cat.t_project WHERE domain = 'regression-project'").trim();
            projectId ??= Number(record.split('\t')[0]);
            assert.ok(projectId > 0);
            assert.equal(record, `${projectId}\t${owner}\tregression-cmdb`);
            for (const query of [{}, { op: 'domains' }]) {
                const { domains } = JSON.parse(await text(path, query));
                assert.ok(domains.includes(name), path);
            }
            const config = await request('mvc/s/config', { op: 'vueData', vueAction: 'projects' }, 'GET', { headers });
            assert.equal(config.status, 200, config.url);
            const project = (await config.json()).projects.find(item => item.domain === name);
            assert.equal(project?.id, projectId);
            assert.equal(project.owner, owner);
            assert.equal(project.cmdbDomain, 'regression-cmdb');
        }
    });

    await t.test('Both monitor endpoints return empty HTML for GET and POST metrics', async () => {
        const metric = { domain, timestamp: date, group: 'test', key: 'orders', value: 2 };
        for (const prefix of prefixes) {
            const path = prefix + 'r/monitor';
            for (const op of ['count', 'avg', 'sum', 'batch']) {
                const params = op === 'batch' ? { op, batch: 'test' } : { op, ...metric };
                for (const method of ['GET', 'POST']) {
                    const response = method === 'GET'
                        ? await request(path, params)
                        : await request(path, {}, method, { body: new URLSearchParams(params) });
                    const label = `${method} ${path} op=${op}`;
                    assert.equal(response.status, 200, label);
                    assert.match(response.headers.get('content-type') || '', /^text\/html;\s*charset=utf-8$/i, label);
                    assert.equal(await response.text(), '', label);
                }
            }
        }
    });

    await t.test('Both launch endpoints advertise the running TCP and HTTP servers', async () => {
        assert.equal((await (await request('mvc')).json()).status, 'UP');
        const params = { ip: '192.0.2.1', env: 'test', hostname: 'orders-node' };
        for (const prefix of prefixes) {
            const response = await request(prefix + 's/launch', params);
            assert.equal(response.status, 200, response.url);
            assert.match(response.headers.get('content-type') || '', /^application\/xml/i, response.url);
            const xml = await response.text();
            assert.match(xml, /<config\b[^>]*>\s*<servers>\s*<server\b[^>]*\/>\s*<\/servers>\s*<\/config>/);
            assert.ok(xml.includes(`ip="${ip}"`), xml);
            assert.ok(xml.includes(`port="${tcp}"`), xml);
            assert.ok(xml.includes(`http-port="${new URL(response.url).port}"`), xml);
            assert.doesNotMatch(xml, /192\.0\.2\.1|orders-node/);
        }
    });

    await t.test('Both router endpoints serve plain addresses and client configuration', async () => {
        for (const prefix of prefixes) {
            const route = op => text(prefix + 's/router', { op, domain, ip });
            const routers = await route('api');
            assert.equal(routers, `${ip}:${tcp};`);
            assert.equal(await text(prefix + 's/router', { domain, ip }), routers);
            assert.equal(await route('model'), '', 'The test database has no daily router report');
            for (const op of ['json', 'properties']) {
                const body = await route(op);
                assert.match(body, /^\{.*\}$/, `${prefix}s/router?op=${op} returned ${body}`);
                const fields = Object.fromEntries(body.slice(1, -1).split(/,\s*/).map(pair => pair.split('=')));
                assert.equal(fields.routers, routers);
                assert.equal(fields.block, 'false');
                assert.equal(fields.sample, '1.0');
                assert.ok(fields.startTransactionTypes.includes('Cache.'));
                assert.equal(fields.matchTransactionTypes, 'SQL');
            }
        }
    });

    // The preceding cases depend on the original single failed order.
    const otherFailures = [order(time, domain, 2, 14, 50, true), order(time, domain, 2, 15, 80, true)];
    await send(tcp, ...otherFailures);
    const problemParams = { domain, date, ip: 'All', urlThreshold: '2000' };
    const problemGroups = [
        { group: 'primary', host: ip, samples: [failure.id], requests: 2 },
        { group: 'secondary', host: hosts[1], samples: otherFailures.map(item => item.id), requests: 3 }
    ];
    const sampleMinute = Math.floor(time / 60000) % 60;

    function problemLinks(page) {
        return [...page.matchAll(/href="\/cat\/mvc\/r\/p\?([^"]+)"/g)].map(([, query]) =>
            Object.fromEntries(new URLSearchParams(query.replaceAll('&amp;', '&'))));
    }

    function problemTrend(page) {
        const match = page.match(/id="errorTrendMeta">([^<]+)<\/div>/);
        assert.ok(match, 'Missing Problem trend');
        return JSON.parse(match[1].replace(/&(?:quot|#0*34);/g, '"'));
    }

    await t.test('Problem groups isolate URL failures, exceptions and sample IDs on both routes', async () => {
        await eventually(async () => {
            const data = await get('r/p', { ...problemParams, op: 'vueData' });
            assert.equal(data.rows.find(row => row.type === 'error')?.count, 3);
        });
        for (const prefix of prefixes) {
            const path = prefix + 'r/p';
            for (const { group, host, samples, requests } of problemGroups) {
                const params = { ...problemParams, group, op: 'vueData', vueAction: 'groupReport' };
                const data = JSON.parse(await text(path, params));
                assert.deepEqual(data.ips, [host]);
                const page = await text(path, { ...problemParams, op: 'groupReport', group });
                const links = [...page.matchAll(/href="\/cat\/mvc\/r\/m\/([^?]+)\?/g)].map(match => match[1]);
                assert.deepEqual([...new Set(links)].sort(), samples);
                for (const [type, status] of [['URL', '/orders/{num}'], ['error', 'OrderException']]) {
                    const entry = data.rows.find(row => row.type === type);
                    const detail = entry.statuses.find(item => item.status === status);
                    assert.equal(entry.count, samples.length);
                    assert.equal(detail.count, samples.length);
                    assert.deepEqual(detail.links.sort(), samples);
                    assert.ok(page.includes(status));
                }
                const transactions = JSON.parse(await text(prefix + 'r/t', { ...params, type: 'URL' }));
                const url = transactions.rows.find(row => row.id === '/orders/{num}');
                assert.equal(url.failCount, samples.length);
                assert.ok(Math.abs(url.failPercent - samples.length / requests) < 0.0001);
            }
            const all = JSON.parse(await text(path, { ...problemParams, op: 'vueData' }));
            assert.equal(all.rows.find(row => row.type === 'error').count, 3);
        }
    });

    await t.test('Problem chart links and Vue graphs retain the group, exception and minute totals', async () => {
        for (const prefix of prefixes) {
            const path = prefix + 'r/p';
            for (const { group, host, samples } of problemGroups) {
                const page = await text(path, { ...problemParams, op: 'groupReport', group });
                const graph = problemLinks(page).find(link => link.status === 'OrderException');
                assert.equal(graph.op, 'groupGraphs');
                assert.equal(graph.group, group);
                assert.equal(graph.urlThreshold, problemParams.urlThreshold);
                const trend = problemTrend(await text(path, graph));
                assert.equal(trend.valueObjects[0][sampleMinute], samples.length);
                const data = JSON.parse(await text(path, { ...graph, op: 'vueGraphData', vueAction: graph.op }));
                assert.deepEqual(JSON.parse(data.errorsTrend).valueObjects, trend.valueObjects);
                const items = JSON.parse(data.distributionChart).items;
                assert.deepEqual(items.map(item => [item.title, item.number]), [[host, samples.length]]);
            }
            const graph = { ...problemParams, type: 'error', status: 'OrderException', op: 'hourlyGraph' };
            assert.equal(problemTrend(await text(path, graph)).valueObjects[0][sampleMinute], 3);
            const hostGraph = { ...graph, ip: hosts[1] };
            assert.equal(problemTrend(await text(path, hostGraph)).valueObjects[0][sampleMinute], 2);
        }
    });

    await t.test('Problem thread and minute links resolve the same failed trace in HTML, Vue and Logview', async () => {
        for (const prefix of prefixes) {
            const path = prefix + 'r/p';
            const group = await text(path, { domain, date, ip, op: 'group' });
            const thread = reportLink(group, 'p', 'main');
            assert.equal(thread.op, 'thread');
            const page = await text(path, thread);
            const detail = problemLinks(page).find(link => link.thread && Number(link.minute) === sampleMinute);
            assert.ok(detail, 'Missing thread detail for sample minute');
            assert.equal(detail.ip, ip);
            assert.equal(detail.group, 'main');
            const data = JSON.parse(await text(path, {
                domain, date, ip, groupName: 'main', op: 'vueData', vueAction: 'thread'
            }));
            assert.ok(data.threadLevelInfo.threads.includes(detail.thread));
            assert.ok(problemLinks(data.threadLevelInfo.datas.join('')).some(link =>
                link.thread === detail.thread && link.minute === detail.minute));
            const fragment = await text(path, detail);
            assert.match(fragment, /OrderException/);
            assert.ok(fragment.includes('/cat/mvc/r/m/' + failure.id + '?'));
            const adjacent = await text(path, { ...detail, minute: (sampleMinute + 1) % 60 });
            assert.ok(!adjacent.includes(failure.id));
            const log = await text(prefix + 'r/m/' + failure.id, { domain });
            assert.match(log, /failed-order-订单-2/);
        }
    });

    await t.test('Problem history retains the custom range and thresholds across group switches and charts', async () => {
        for (const prefix of prefixes) {
            const path = prefix + 'r/p';
            const params = { ...problemParams, ...historyRange, op: 'historyGroupReport', group: 'primary' };
            const page = await text(path, params);
            assert.ok(page.includes(historyPeriod));
            const other = reportLink(page, 'p', 'secondary');
            assert.equal(other.op, params.op);
            assert.equal(other.startDate, params.startDate);
            assert.equal(other.endDate, params.endDate);
            assert.equal(other.urlThreshold, params.urlThreshold);
            const data = JSON.parse(await text(path, { ...other, op: 'vueData', vueAction: other.op }));
            assert.equal(data.group, 'secondary');
            assert.deepEqual(data.rows, []);
            for (const op of ['historyGraph', 'historyGroupGraph']) {
                const graph = { ...other, op, ip: 'All', type: 'error', status: 'OrderException' };
                const trend = problemTrend(await text(path, graph));
                assert.equal(trend.size, 2880);
                assert.equal(trend.start, '2025/02/01 00:00');
                assert.deepEqual(trend.values, [[]]);
                const vue = JSON.parse(await text(path, { ...graph, op: 'vueGraphData', vueAction: op }));
                assert.deepEqual(JSON.parse(vue.errorsTrend), trend);
            }
        }
    });

    // Query a closed hour through the database while keeping the original Logview IDs.
    const historyHour = timestamp(time - 3 * hour).slice(0, 13).replace(/[- ]/g, '');
    function prepareReload(home) {
        const reports = key => join(home, 'bucket', 'report', key.slice(0, 8), key.slice(8));
        cpSync(reports(date), reports(historyHour), { recursive: true });
        const config = ['transaction', 'problem'].map(name =>
            `<report-type id="${name}"><report-period id="${historyHour}"/></report-type>`).join('');
        sql(`UPDATE cat.t_config SET content = '<report-reload-config>${config}</report-reload-config>'
            WHERE name = 'report-reload-config'`);
    }

    async function hourlyRecords() {
        // ReportReloadTask runs at the first minute boundary after startup.
        return eventually(async () => {
            await delay(1000);
            const result = sql(`SELECT r.name, r.id, HEX(c.content)
                FROM cat.t_hourly_report r LEFT JOIN cat.t_hourly_report_content c
                    ON c.report_id = r.id AND c.period = r.period
                WHERE r.domain = 'orders' AND r.name IN ('transaction', 'problem')
                    AND r.period = STR_TO_DATE('${historyHour}', '%Y%m%d%H')
                ORDER BY r.name, r.id`);
            const records = result.trim().split(/\r?\n/).map(line => line.split('\t'));
            assert.deepEqual(records.map(record => record[0]), ['problem', 'transaction']);
            for (const [name, id, content] of records) {
                assert.match(id, /^\d+$/);
                assert.match(content, /^[0-9A-F]+$/, name);
            }
            return records;
        }, 90000);
    }

    async function checkHistoricalOrders() {
        const url = await row('t', 'URL', '/orders/{num}', 2, { date: historyHour });
        assert.deepEqual([url.failCount, url.avg, url.messageUrl], [1, 20, failure.id]);
        // The Problem group scenarios added two more failed orders on the second host.
        const all = await row('t', 'URL', '/orders/{num}', 5, { date: historyHour, ip: 'All' });
        assert.deepEqual([all.failCount, all.avg], [3, 44]);
    }

    const roleDomain = 'permission-orders';
    const originalOwner = 'platform';
    const newOwner = '订单团队';
    function prepareProjectPermissions() {
        sql(`INSERT INTO cat.t_project(domain, owner, email, phone) VALUES ('${roleDomain}', '${originalOwner}', '', '');
            UPDATE cat.t_config SET content = '<user-config><user id="reader" role="2"/></user-config>'
                WHERE name = 'user-config';
            UPDATE cat.t_config SET content = '<resource-config>
                <resource path="/s/config" op="projects" role="2"/>
                <resource path="/s/config" op="vueData" role="2"/>
                <resource path="/s/config" op="updateSubmit" role="3"/>
                <resource path="/s/config" op="*" role="3"/>
            </resource-config>' WHERE name = 'resource-config';`);
    }

    await t.test('Logview retrieves both message IDs from disk after checkpoint and restart', async () => {
        // This boot also exercises distinct accounts on the loopback-only test server.
        await restart(home => {
            prepareReload(home);
            prepareProjectPermissions();
        }, 'NOP');
        await checkLogview();
        for (const prefix of prefixes) {
            const page = await text(prefix + 'r/m/' + failure.id, { domain, ip });
            assert.match(page, /findOrder/);
            assert.match(page, /failed-order-订单-2/);
            assert.doesNotMatch(page, /request-1/);
        }
    });

    const roleProjectId = Number(sql(`SELECT id FROM cat.t_project WHERE domain = '${roleDomain}'`).trim());
    const auditCount = () => Number(sql('SELECT COUNT(*) FROM cat.t_config_modification').trim());
    const previousCount = auditCount();

    async function checkRoleProject(headers, owner, writes) {
        for (const prefix of prefixes) {
            const data = await configData(prefix + 's/config', headers, 'projects', { domain: roleDomain });
            assert.equal(data.project.id, roleProjectId);
            assert.equal(data.project.domain, roleDomain);
            assert.equal(data.project.owner, owner);
        }
        const saved = sql(`SELECT domain, owner FROM cat.t_project WHERE id = ${roleProjectId}`).trim();
        assert.equal(saved, `${roleDomain}\t${owner}`);
        assert.equal(auditCount(), previousCount + writes);
    }

    await t.test('Anonymous and read-only project changes are denied, then admin updates once', async () => {
        assert.ok(roleProjectId > 0);
        const reader = await loginHeaders('mvc/', '/cat/mvc/s/config?op=projects', 'reader');
        const fields = { 'project.id': roleProjectId, 'project.domain': roleDomain, 'project.owner': newOwner };
        const params = { op: 'updateSubmit', vue: true };
        await checkRoleProject(reader, originalOwner, 0);

        for (const prefix of prefixes) {
            const path = prefix + 's/config';
            await expectLogin(path, params, 'POST', { body: new URLSearchParams(fields) });
            await checkRoleProject(reader, originalOwner, 0);

            const denied = await request(path, params, 'POST', { headers: reader, body: new URLSearchParams(fields) });
            assert.equal(denied.status, 302, path);
            const error = new URL(denied.headers.get('location'), denied.url);
            assert.equal(error.pathname + error.search, '/cat/mvc/vue/s/permission?op=error');
            await checkRoleProject(reader, originalOwner, 0);
        }

        const admin = await adminHeaders('mvc/', '/cat/mvc/s/config?op=projects');
        assert.equal(await submitConfig('mvc/s/config', admin, 'updateSubmit', fields), roleDomain);
        const reload = await configData('mvc/s/config', admin, 'updateSubmit', { domain: roleDomain, opState: true });
        assert.equal(reload.project.owner, newOwner);
        await checkRoleProject(reader, newOwner, 1);
        const audit = sql(`SELECT account_name, user_name, action_name, argument
            FROM cat.t_config_modification ORDER BY id DESC LIMIT 1`).trim().split('\t');
        assert.deepEqual(audit.slice(0, 3), ['admin', 'admin', 'updateSubmit']);
        const args = JSON.parse(audit[3]);
        assert.equal(args.opState, true);
        assert.equal(args['project.domain'], roleDomain);
        assert.equal(args['project.id'], String(roleProjectId));
    });

    await t.test('Hourly reload preserves counts and restores missing content under the same IDs', async () => {
        const before = await hourlyRecords();
        await checkHistoricalOrders();
        const problemId = before[0][1];
        await restart(() => {
            const deleted = sql(`DELETE FROM cat.t_hourly_report_content WHERE report_id = ${problemId}; SELECT ROW_COUNT()`);
            assert.equal(deleted.trim(), '1');
        });
        const after = await hourlyRecords();
        assert.deepEqual(after, before);
        await checkHistoricalOrders();
    });

    await t.test('Project ID, owner and a single admin update survive restart and Vue reloads', async () => {
        const admin = await adminHeaders('', '/cat/s/config?op=projects');
        await checkRoleProject(admin, newOwner, 1);
    });

    await t.test('Historical Problem links open the original failed SQL trace on both routes', async () => {
        const params = { ...query, date: historyHour };
        for (const prefix of prefixes) {
            const problem = JSON.parse(await text(prefix + 'r/p', params));
            const error = problem.rows.find(item => item.type === 'error');
            const exception = error.statuses.find(item => item.status === 'OrderException');
            assert.equal(exception.count, 1);
            assert.deepEqual(exception.links, [failure.id]);
            const trace = JSON.parse(await text(prefix + 'r/m/' + exception.links[0], params));
            assert.equal(trace.messageId, failure.id);
            assert.match(trace.logView, /findOrder/);
            assert.match(trace.logView, /failed-order-订单-2/);
            assert.doesNotMatch(trace.logView, /request-1/);
        }
    });
});
