<template>
  <section class="document-section browser-monitor" aria-label="浏览器监控">
    <el-tabs v-model="activeTab" @tab-change="selectTab">
      <el-tab-pane label="web访问" name="report" lazy>
        <h2>Browser使用说明</h2>
        <p>在浏览器端通过 cortext 框架埋点，采集 Web 页面的 Ajax 请求。按地区、运营商等维度分析接口响应速度，了解用户实际的访问体验。</p>
        <p>下图展示了 <code>shopweb-suggestShop</code> 接口在一段时间内的访问情况。</p>
        <img :src="`${imageRoot}/userMonitor/userMonitor02.png`" alt="shopweb-suggestShop 接口访问情况" width="2258" height="1400">

        <h2>配置</h2>
        <img :src="`${imageRoot}/userMonitor/userMonitor04.png`" alt="Web 接口监控配置" width="2466" height="788">

        <h2>告警</h2>
        <h3>配置一览表</h3>
        <img :src="`${imageRoot}/userMonitor/userMonitor08.png`" alt="Web 访问告警配置一览表" width="2466" height="492">
        <h3>配置告警规则</h3>
        <ol class="document-list">
          <li>为告警命名，选择要监控的指标，包括<strong>请求数、访问成功率、响应时间</strong>。</li>
          <li>按时间段分别设置监控规则。同一告警可以包含多条规则。</li>
          <li>一条规则可以包含多个监控条件。满足任意一个条件即可触发告警。</li>
          <li>一个条件可以包含多个子条件。所有子条件同时满足时，该条件才成立。</li>
        </ol>
        <img :src="`${imageRoot}/userMonitor/userMonitor09.png`" alt="Web 访问告警规则和触发条件" width="2464" height="884">
      </el-tab-pane>

      <el-tab-pane label="接口文档" name="interface" lazy>
        <BrowserMonitorApi />
      </el-tab-pane>

      <el-tab-pane label="JS告警配置" name="alert" lazy>
        <h2>前端JS告警</h2>
        <p>当某个页面在一分钟内抛出的 JavaScript 错误总数超过设定的阈值时，系统会发出告警。</p>
        <h2>监控规则配置</h2>
        <img :src="`${imageRoot}/alert/frontendException.png`" alt="前端 JS 告警规则配置示例" width="1908" height="568">
        <ul class="document-list">
          <li><strong>模块名称</strong>指需要监控的业务模块。</li>
          <li><strong>报错等级</strong>指定要统计的 JS 错误级别。</li>
          <li><strong>告警阈值</strong>是每分钟允许的最大错误数。</li>
          <li><strong>联系人邮件</strong>填写告警接收人的邮箱，多个地址用逗号分隔。</li>
        </ul>
        <h2>规则更新</h2>
        <ol class="document-list">
          <li>在旧版管理后台，选择 Config → JS告警。</li>
          <li>点击“新增”或已有网址旁的“编辑”，填写规则并提交。列表更新后，规则生效。</li>
        </ol>
        <h2>告警策略配置</h2>
        <ol class="document-list">
          <li>在旧版管理后台，选择 Config → 监控告警配置 → 告警类型设置。</li>
          <li>找到 <code>id="Js"</code> 的 <code>type</code> 元素，保留唯一的 <code>id="Js"</code> 的 <code>group</code> 元素。</li>
          <li>编辑该组下的 <code>level</code> 元素，将 <code>send</code> 属性设为 <code>mail</code>、<code>weixin</code> 或 <code>sms</code>。</li>
          <li>提交后出现“操作成功”提示，表示策略已生效。</li>
        </ol>
      </el-tab-pane>
    </el-tabs>
  </section>
</template>

<script setup lang="ts">
import { onMounted, onUnmounted, ref } from 'vue'
import type { TabPaneName } from 'element-plus'
import BrowserMonitorApi from './BrowserMonitorApi.vue'

defineProps<{ imageRoot: string }>()

function tabFromHash() {
  const name = window.location.hash.slice(1)
  return name === 'interface' || name === 'alert' ? name : 'report'
}

const activeTab = ref(tabFromHash())

function selectTab(name: TabPaneName) {
  window.location.hash = String(name)
}

function syncTab() {
  activeTab.value = tabFromHash()
}

onMounted(() => window.addEventListener('hashchange', syncTab))
onUnmounted(() => window.removeEventListener('hashchange', syncTab))
</script>

<style scoped>
.browser-monitor :deep(.el-tabs__item) {
  font-size: 15px;
  font-weight: 600;
}

.browser-monitor :deep(h3) {
  margin: 18px 0 8px;
  font-size: 16px;
}

.browser-monitor img {
  display: block;
  max-width: min(100%, 1200px);
  height: auto;
  margin-bottom: 16px;
  border: 1px solid #d9e1ec;
  border-radius: 6px;
}
</style>
