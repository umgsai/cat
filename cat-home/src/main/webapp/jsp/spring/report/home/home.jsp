<%@ page session="false" language="java" pageEncoding="UTF-8" %>
<%@ page contentType="text/html; charset=utf-8" %>
<%@ taglib prefix="c" uri="http://java.sun.com/jsp/jstl/core" %>
<c:set var="contextPath" value="${pageContext.request.contextPath}" />
<c:set var="docName" value="${empty docName ? 'index' : docName}" />
<c:set var="domain" value="${empty domain ? 'cat' : domain}" />
<c:set var="ipAddress" value="${empty ipAddress ? 'All' : ipAddress}" />
<c:set var="date" value="${empty date ? '' : date}" />
<c:set var="reportType" value="${empty reportType ? 'day' : reportType}" />
<c:url var="documentUrl" value="/mvc/r/home">
	<c:param name="op" value="view" />
	<c:param name="domain" value="${domain}" />
	<c:param name="ip" value="${ipAddress}" />
	<c:param name="date" value="${date}" />
	<c:param name="reportType" value="${reportType}" />
</c:url>
<c:url var="applicationUrl" value="/mvc/r/t">
	<c:param name="op" value="view" />
	<c:param name="domain" value="${domain}" />
	<c:param name="ip" value="${ipAddress}" />
	<c:param name="date" value="${date}" />
	<c:param name="reportType" value="${reportType}" />
</c:url>
<!doctype html>
<html lang="en">
<head>
	<meta http-equiv="X-UA-Compatible" content="IE=edge,chrome=1">
	<meta charset="utf-8">
	<title>CAT</title>
	<meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0">
	<link rel="stylesheet" type="text/css" href="${contextPath}/assets/css/bootstrap.min.css">
	<link rel="stylesheet" type="text/css" href="${contextPath}/assets/css/font-awesome.min.css">
	<link rel="stylesheet" type="text/css" href="${contextPath}/assets/css/jquery-ui.min.css">
	<link rel="stylesheet" type="text/css" href="${contextPath}/assets/css/ace-fonts.css">
	<link rel="stylesheet" type="text/css" href="${contextPath}/assets/css/ace.min.css" id="main-ace-style">
	<link rel="stylesheet" type="text/css" href="${contextPath}/assets/css/ace-skins.min.css">
	<link rel="stylesheet" type="text/css" href="${contextPath}/assets/css/ace-rtl.min.css">
	<link rel="stylesheet" type="text/css" href="${contextPath}/css/body.css">
	<link rel="stylesheet" type="text/css" href="${contextPath}/js/jquery.datetimepicker.css">
	<script src="${contextPath}/assets/js/jquery.min.js"></script>
	<script src="${contextPath}/assets/js/ace-extra.min.js"></script>
	<script src="${contextPath}/assets/js/bootstrap.min.js"></script>
	<script src="${contextPath}/js/highcharts.js"></script>
	<script src="${contextPath}/js/baseGraph.js"></script>
	<script src="${contextPath}/js/jquery.datetimepicker.js"></script>
	<script src="${contextPath}/assets/js/jquery-ui.min.js"></script>
	<script src="${contextPath}/assets/js/jquery.ui.touch-punch.min.js"></script>
	<script src="${contextPath}/assets/js/ace-elements.min.js"></script>
	<script src="${contextPath}/assets/js/ace.min.js"></script>
</head>
<body class="no-skin">
	<c:set var="navbarDocumentDisabled" value="true" scope="request" />
	<c:set var="navbarShowLogin" value="true" scope="request" />
	<jsp:include page="../common/navbar.jsp" />
	<div class="main-container" id="main-container">
		<script type="text/javascript">
			try { ace.settings.check('main-container', 'fixed'); } catch (e) { console.warn('Failed to restore main-container fixed setting.', e); }
		</script>
		<div id="sidebar" class="sidebar responsive">
			<script type="text/javascript">
				try { ace.settings.check('sidebar', 'fixed'); } catch (e) { console.warn('Failed to restore sidebar fixed setting.', e); }
			</script>
			<ul class="nav nav-list" style="top: 0px;">
				<li id="indexButton" class="${docName eq 'index' ? 'active' : ''}">
					<a href="<c:out value='${documentUrl}' />&amp;docName=index">
						<i class="menu-icon glyphicon glyphicon-home"></i>
						<span class="menu-text">项目首页</span>
					</a>
					<b class="arrow"></b>
				</li>
				<li id="releaseButton" class="${docName eq 'release' ? 'active' : ''}">
					<a href="<c:out value='${documentUrl}' />&amp;docName=release">
						<i class="menu-icon glyphicon glyphicon-book"></i>
						<span class="menu-text">版本说明</span>
					</a>
					<b class="arrow"></b>
				</li>
				<li id="pluginButton" class="${docName eq 'plugin' ? 'active' : ''}">
					<a href="<c:out value='${documentUrl}' />&amp;docName=plugin">
						<i class="menu-icon fa fa-key"></i>
						<span class="menu-text">插件扩展</span>
					</a>
					<b class="arrow"></b>
				</li>
				<li id="browserMonitorButton" class="${docName eq 'browserMonitor' ? 'active' : ''}">
					<a href="<c:out value='${documentUrl}' />&amp;docName=browserMonitor">
						<i class="menu-icon fa fa-globe"></i>
						<span class="menu-text">浏览器监控</span>
					</a>
					<b class="arrow"></b>
				</li>
			</ul>
			<div class="sidebar-toggle sidebar-collapse" id="sidebar-collapse">
				<i class="ace-icon fa fa-angle-double-left" data-icon1="ace-icon fa fa-angle-double-left" data-icon2="ace-icon fa fa-angle-double-right"></i>
			</div>
			<script type="text/javascript">
				try { ace.settings.check('sidebar', 'collapsed'); } catch (e) { console.warn('Failed to restore sidebar collapsed setting.', e); }
			</script>
		</div>
		<div class="main-content">
			<div style="padding-top:2px;padding-right:8px;">
				<div class="tab-content">
					<c:choose>
						<c:when test="${docName eq 'release'}">
							<jsp:include page="releasenotes.jsp" />
						</c:when>
						<c:when test="${docName eq 'plugin'}">
							<jsp:include page="plugin.jsp" />
						</c:when>
						<c:when test="${docName eq 'browserMonitor'}">
							<jsp:include page="browser.jsp" />
						</c:when>
						<c:otherwise>
							<jsp:include page="index.jsp" />
						</c:otherwise>
					</c:choose>
				</div>
				<c:if test="${not empty content}">
					<div class="thread-dump-content">
						${content}
					</div>
				</c:if>
				<br>
				<br>
				<c:url var="checkpointUrl" value="/mvc/r/home">
					<c:param name="op" value="checkpoint" />
					<c:param name="domain" value="${domain}" />
					<c:param name="date" value="${date}" />
				</c:url>
				<a href="<c:out value='${checkpointUrl}' />" style="color:#FFF">Do checkpoint here</a>
			</div>
		</div>
	</div>
	<script type="text/javascript">
		$(document).ready(function() {
			$("#nav_application").click(function() {
				window.location.href = "${applicationUrl}";
			});
			$("#nav_config").click(function() {
				window.location.href = "${contextPath}/mvc/s/config?op=projects";
			});
		});
	</script>
</body>
</html>
