import assert from 'node:assert/strict';
import { once } from 'node:events';
import { createConnection } from 'node:net';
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

function order(time, app, host, index, duration, failed = false) {
    const id = `${app}-7f00000${host}-${Math.floor(time / hour)}-${index}`;
    const header = ['PT1', app, 'node' + host, '127.0.0.' + host, 'main', '42', 'worker', id, '', '', ''];
    const start = timestamp(time);
    const path = '/orders/' + (100 + index);
    const status = failed ? 'ERROR' : '0';
    const lines = [
        header.join('\t'),
        `t${start}\tURL\t${path}\t`,
        `A${start}\tSQL\tfindOrder\t0\t3000us\torder-${index}\t`,
        `E${start}\tCache\tlookup\t0\thit\t`
    ];
    if (failed) lines.push(`E${start}\tException\tOrderException\tERROR\tfailed-order-订单-${index}\t`);
    lines.push(`T${timestamp(time + duration)}\tURL\t${path}\t${status}\t${duration * 1000}us\trequest-${index}\t`);
    return { id, bytes: frame(lines.join('\n') + '\n') };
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
    const { tcp, get } = await startCat(t);
    const time = Date.now();
    const date = timestamp(time).slice(0, 13).replace(/[- ]/g, '');
    const query = { op: 'vueData', domain, date, ip };
    const success = order(time, domain, 1, 1, 10);
    const failure = order(time, domain, 1, 2, 30, true);
    await send(tcp, success, failure, order(time, domain, 2, 3, 50), order(time, 'billing', 1, 4, 90));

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

    await t.test('Logview retrieves the correct nested messages for each ID', async () => {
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
    });
});
