<template>
  <div class="browser-api">
    <h2>用户端监控文档</h2>
    <p>从浏览器端监控 Ajax 接口的可用性和延迟，按城市、运营商等维度汇总结果。通常每个应用选择 1 至 2 个关键接口，页面整体加载情况需单独测速。</p>

    <h2>外部监控API文档</h2>
    <p>移动端和 Web 端使用不同的上报接口。以下是旧版 Web 接口，示例中的 <code>{ip}</code> 和 <code>cat.dp</code> 分别代表上报服务和 CAT 服务的地址，请按实际部署替换。</p>

    <section v-for="endpoint in endpoints" :key="endpoint.path">
      <h3>{{ endpoint.title }}</h3>
      <pre>http://{ip}/web-broker-service/api/{{ endpoint.path }}</pre>
      <div class="report-table-wrap">
        <table class="report-table" :aria-label="`${endpoint.title}参数`">
          <thead>
            <tr><th>参数</th><th>实际名称</th><th>描述</th><th>类型与取值</th></tr>
          </thead>
          <tbody>
            <tr v-for="[key, name, description, type] in endpoint.fields" :key="key">
              <td><code>{{ key }}</code></td><td>{{ name }}</td><td>{{ description }}</td><td>{{ type }}</td>
            </tr>
          </tbody>
        </table>
      </div>
      <template v-if="endpoint.path === 'log'">
        <p>批量 POST 时，保留前缀 <code>v=1&amp;c=</code>，只对后面的日志内容做 URL 编码。字段之间用制表符（TAB）分隔，记录之间用换行符（ENTER）分隔。</p>
        <div class="report-table-wrap">
          <table class="report-table" aria-label="日志内容字段顺序">
            <thead>
              <tr><th>字段</th><th>描述</th><th>类型与取值</th></tr>
            </thead>
            <tbody>
              <tr v-for="[name, description, type] in logFields" :key="name">
                <td><code>{{ name }}</code></td><td>{{ description }}</td><td>{{ type }}</td>
              </tr>
            </tbody>
          </table>
        </div>
        <p>编码前的请求内容示例</p>
        <pre>{{ logExample }}</pre>
      </template>
    </section>

    <h2>Web测速日报表数据获取接口</h2>
    <h3>测速点获取</h3>
    <pre>http://cat.dp/cat/r/browser?op=speedConfigFetch&amp;type={type}</pre>
    <p><code>type</code> 可选 <code>xml</code> 或 <code>json</code>。以下 JSON 示例列出页面及其测速点。</p>
    <pre>{{ JSON.stringify(speedConfig, null, 2) }}</pre>

    <h3>数据获取</h3>
    <pre>http://cat.dp/cat/r/browser?op=speedJson&amp;query1={query}</pre>
    <p><code>query1</code> 按以下顺序组合查询条件，保留空字段之间的分号。</p>
    <pre>{date};{page};{stepId};{network};{platform};{city};{operator};{source}</pre>
    <ul class="document-list">
      <li><code>date</code> 使用 <code>YYYY-MM-DD</code> 格式。</li>
      <li><code>page</code> 由页面 ID 和名称组成，格式为 <code>pageId|pageName</code>。<code>stepId</code> 是测速点 ID。</li>
      <li><code>network</code>、<code>platform</code>、<code>city</code>、<code>operator</code> 和 <code>source</code> 为整数，留空时查询全部数据。取值见 <code>http://cat.dp/cat/s/web?op=webConstants</code>。</li>
    </ul>
    <p>例如，查询 2015 年 11 月 25 日页面 <code>1|testpage</code> 上编号为 1 的测速点。</p>
    <pre>http://cat.dp/cat/r/browser?op=speedJson&amp;query1=2015-11-25;1|testpage;1;;;;;</pre>
    <p><code>webSpeedSummarys</code> 包含当天的聚合值，<code>webSpeedDetails</code> 按 5 分钟汇总访问次数和平均响应时间。以下示例展示前两个时间段。</p>
    <pre>{{ JSON.stringify(speedReport, null, 2) }}</pre>
  </div>
</template>

<script setup lang="ts">
const version = ['v', 'version', 'API 版本号', '1']
const timestamp = ['t', 'timestamp', '发生时间', 'long，Unix 时间戳（毫秒）']
const network = ['n', 'network', '网络类型', '整数，0 未知，1 Wi-Fi，2 2G，3 3G，4 4G。旧版 iOS 仅区分 3G 和 Wi-Fi。']
const levels = 'String，ERROR、WARN、INFO、DEV'

const endpoints = [
  {
    title: 'Web单次接口',
    path: 'ajax',
    fields: [
      version,
      ['ts', 'timestamp', '发生时间', 'long，Unix 时间戳（毫秒）'],
      ['tu', 'targetUrl', '调用的 URL 或 API', 'String'],
      ['d', 'duration', '访问耗时', 'long，毫秒'],
      ['c', 'code', '返回结果码', '整数'],
      ['s', 'requestByte', '发送字节数', '整数，字节'],
      ['r', 'responseByte', '接收字节数', '整数，字节'],
      network
    ]
  },
  {
    title: 'JS 错误上报接口',
    path: 'js',
    fields: [
      version,
      timestamp,
      ['msg', 'message', '错误类型和简要信息', 'String'],
      ['n', 'appName', '发生错误的应用模块', 'String'],
      ['l', 'level', '错误等级', levels],
      ['a', 'agent', '浏览器信息', 'String'],
      ['id', 'dpid', '用于搜索错误日志的用户 ID', 'String'],
      ['data', 'data', '详细错误信息', 'String，无详情时传空字符串']
    ]
  },
  {
    title: 'Web原始日志上报接口',
    path: 'log',
    fields: [version, ['c', 'content', '批量日志内容', 'URL 编码后的字符串']]
  },
  {
    title: 'Web测速上报接口',
    path: 'speed',
    fields: [
      ['v', 'version', 'API 版本号', '2'],
      timestamp,
      network,
      ['p', 'platform', '平台类型', '整数'],
      ['source', 'source', '来源', '整数'],
      ['w', 'page', '配置页面中的 Web 页面 ID', '整数'],
      ['speedparams', '测速点', '各测速点的加载时间', '按“测速点编号-毫秒数”填写，用 TAB 分隔。例如 1-1\\t2-10\\t3-100 表示三个测速点分别耗时 1、10 和 100 毫秒。']
    ]
  }
]

const logFields = [
  ['timestamp', '发生时间', 'long，Unix 时间戳（毫秒）'],
  ['level', '日志等级', levels],
  ['requestId', '用户 ID', 'String'],
  ['appName', '应用名', 'String'],
  ['url', '请求访问的 URL', 'String'],
  ['message', '日志信息', 'String']
]

const logExample = `v=1&c=1400037748182\tERROR\t11233333\tshopInfo\turl1\ttest1
1400037748182\tINFO\t22339283\tshopInfo\turl2\ttest2
1400037748182\tWARN\t13456664\tshopInfo\turl3\ttest3`

const steps = {
  1: { id: 1, title: 'unloadEventStart' },
  2: { id: 2, title: 'unloadEventEnd' }
}
const speedConfig = {
  speeds: {
    1: { id: 1, page: 'testpage', steps },
    2: { id: 2, page: 'homepage', steps }
  }
}
const speedReport = {
  webSpeedSummarys: {
    当前值: { period: '2015-11-25 00:00:00', minuteOrder: 0, accessNumberSum: 781, responseTimeAvg: 2.381562099871959 }
  },
  webSpeedDetails: {
    当前值: [
      { period: '2015-11-25 00:00:00', minuteOrder: 0, accessNumberSum: 30, responseTimeAvg: 1.6 },
      { period: '2015-11-25 00:00:00', minuteOrder: 5, accessNumberSum: 39, responseTimeAvg: 3.3076923076923075 }
    ]
  }
}
</script>

<style scoped>
.browser-api {
  max-width: 1100px;
  overflow-wrap: anywhere;
}

.browser-api pre {
  overflow-x: auto;
  margin: 8px 0 14px;
  border-radius: 5px;
  padding: 10px 14px;
  background: #f3f6fa;
  font-size: 14px;
  tab-size: 4;
}

.browser-api .report-table {
  min-width: 540px;
  margin-bottom: 16px;
  text-align: left;
}

.browser-api th,
.browser-api td:first-child {
  white-space: nowrap;
}
</style>
