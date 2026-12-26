package com.dianping.cat.home.spring.web;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

import org.junit.Assert;
import org.junit.Test;

import com.dianping.cat.system.page.login.service.Credential;
import com.dianping.cat.system.page.login.service.LoginMember;
import com.dianping.cat.system.page.login.service.Session;
import com.dianping.cat.system.page.login.service.SigninContext;
import com.dianping.cat.system.page.login.service.SigninService;

public class SpringMvcLoginControllerTest {

	private static class StubSigninService extends SigninService {
		private Session m_session;

		private Credential m_credential;

		private int m_signinCount;

		private int m_signoutCount;

		@Override
		public Session signin(SigninContext ctx, Credential credential) {
			m_signinCount++;
			m_credential = credential;
			return m_session;
		}

		@Override
		public void signout(SigninContext ctx) {
			m_signoutCount++;
		}
	}

	private static class Fixture {
		private final StubSigninService signinService = new StubSigninService();

		private final SpringMvcLoginController controller = new SpringMvcLoginController();

		private final SpringMvcControllerTestSupport.Dispatcher dispatcher = new SpringMvcControllerTestSupport.Dispatcher();

		private final SpringMvcControllerTestSupport.ResponseState state = new SpringMvcControllerTestSupport.ResponseState();

		private final Map<String, Object> attributes = new HashMap<String, Object>();

		Fixture() {
			SpringMvcControllerTestSupport.inject(controller, "signinService", signinService);
		}

		void callGet(Map<String, String> parameters) throws Exception {
			controller.login(SpringMvcControllerTestSupport.request(parameters, attributes, "/cat/s/login", dispatcher),
			      SpringMvcControllerTestSupport.response(state));
		}

		void callPost(Map<String, String> parameters) throws Exception {
			controller.submit(SpringMvcControllerTestSupport.request(parameters, attributes, "/cat/s/login", dispatcher),
			      SpringMvcControllerTestSupport.response(state));
		}
	}

	private static Session session() {
		LoginMember member = new LoginMember();

		member.setUserName("admin");
		return new Session(member);
	}

	@Test
	public void shouldForwardToLoginPageAndKeepReturnUrl() throws Exception {
		Fixture fixture = new Fixture();
		Map<String, String> parameters = new HashMap<String, String>();

		parameters.put("rtnUrl", "/cat/mvc/r/e?op=view");
		fixture.callGet(parameters);

		Assert.assertEquals("/mvc/vue/s/login", fixture.dispatcher.target);
		Assert.assertEquals(1, fixture.dispatcher.forwardCount);
		Assert.assertEquals("/cat/mvc/r/e?op=view", fixture.attributes.get("rtnUrl"));
		Assert.assertNull(fixture.attributes.get("loginError"));
		Assert.assertNull(fixture.state.redirect);
		Assert.assertEquals(0, fixture.signinService.m_signinCount);
	}

	@Test
	public void shouldNotOverrideExistingReturnUrlAttribute() throws Exception {
		Fixture fixture = new Fixture();

		fixture.attributes.put("rtnUrl", "preset");
		fixture.callGet(SpringMvcControllerTestSupport.params("rtnUrl", "/other"));

		Assert.assertEquals("preset", fixture.attributes.get("rtnUrl"));
	}

	@Test
	public void shouldSignOutAndRedirectToDefaultPage() throws Exception {
		Fixture fixture = new Fixture();

		fixture.callGet(SpringMvcControllerTestSupport.params("op", "logout"));

		Assert.assertEquals(1, fixture.signinService.m_signoutCount);
		Assert.assertEquals("/cat/mvc/vue/s/config?op=projects", fixture.state.redirect);
		Assert.assertEquals(0, fixture.dispatcher.forwardCount);
	}

	@Test
	public void shouldRedirectToDefaultPageAfterSuccessfulLogin() throws Exception {
		Fixture fixture = new Fixture();

		fixture.signinService.m_session = session();
		fixture.callPost(SpringMvcControllerTestSupport.params("account", "admin", "password", "secret"));

		Assert.assertEquals(1, fixture.signinService.m_signinCount);
		Assert.assertEquals("admin", fixture.signinService.m_credential.getAccount());
		Assert.assertEquals("secret", fixture.signinService.m_credential.getPassword());
		Assert.assertEquals("/cat/mvc/vue/s/config?op=projects", fixture.state.redirect);
	}

	@Test
	public void shouldRedirectToRequestedReturnUrlAfterSuccessfulLogin() throws Exception {
		Fixture fixture = new Fixture();

		fixture.signinService.m_session = session();
		fixture.callPost(SpringMvcControllerTestSupport.params("account", "admin", "password", "secret", "rtnUrl",
		      "/cat/mvc/r/e?op=view"));

		Assert.assertEquals("/cat/mvc/r/e?op=view", fixture.state.redirect);
	}

	@Test
	public void shouldKeepTheOriginalPathAndQueryAfterLogin() throws Exception {
		for (String path : new String[] { "/s/config", "/mvc/s/config", "/mvc/vue/s/config" }) {
			String target = "/monitor" + path + "?op=projects&name=A%26B&from=/cat/s/login";
			Assert.assertEquals(target, loginRedirect("/monitor", target));
		}
	}

	@Test
	public void shouldResolveLoginLoopsWithinTheDeploymentContext() throws Exception {
		for (String context : new String[] { "", "/monitor" }) {
			String fallback = context + "/mvc/vue/s/config?op=projects";
			for (String path : new String[] { "/s/login?op=logout", "/mvc/s/login", "/mvc/vue/s/login" }) {
				Assert.assertEquals(fallback, loginRedirect(context, context + path));
			}
		}
		String fallback = "/monitor/mvc/vue/s/config?op=projects";
		Assert.assertEquals(fallback, loginRedirect("/monitor", "/other/s/config"));
		Assert.assertEquals(fallback, loginRedirect("/monitor", "/monitor/s/config?op=%"));
	}

	private String loginRedirect(String context, String target) throws Exception {
		Fixture fixture = new Fixture();
		fixture.signinService.m_session = session();
		var params = Map.of("account", "admin", "password", "secret", "rtnUrl", target);
		fixture.controller.submit(SpringMvcControllerTestSupport.request(context, context + "/mvc/s/login", params,
				fixture.attributes, fixture.dispatcher), SpringMvcControllerTestSupport.response(fixture.state));
		return fixture.state.redirect;
	}

	@Test
	public void shouldRejectLoginLoopReturnUrl() throws Exception {
		Fixture fixture = new Fixture();

		fixture.signinService.m_session = session();
		fixture.callPost(SpringMvcControllerTestSupport.params("account", "admin", "password", "secret", "rtnUrl",
		      "/cat/s/login?op=logout"));

		Assert.assertEquals("/cat/mvc/vue/s/config?op=projects", fixture.state.redirect);

		Fixture vueLogin = new Fixture();

		vueLogin.signinService.m_session = session();
		vueLogin.callPost(SpringMvcControllerTestSupport.params("account", "admin", "password", "secret", "rtnUrl",
		      "/cat/mvc/vue/s/login"));

		Assert.assertEquals("/cat/mvc/vue/s/config?op=projects", vueLogin.state.redirect);
	}

	@Test
	public void shouldRedirectBackWithErrorWhenLoginFails() throws Exception {
		Fixture fixture = new Fixture();
		String rtnUrl = "/cat/mvc/r/e?op=view";

		fixture.callPost(SpringMvcControllerTestSupport.params("account", "admin", "password", "wrong", "rtnUrl",
		      rtnUrl));

		Assert.assertEquals(1, fixture.signinService.m_signinCount);
		String expected = "/cat/mvc/vue/s/login?error=biz.login&rtnUrl="
		      + URLEncoder.encode(rtnUrl, StandardCharsets.UTF_8);

		Assert.assertEquals(expected, fixture.state.redirect);
	}

	@Test
	public void shouldRedirectWithErrorOnlyWhenReturnUrlMissing() throws Exception {
		Fixture fixture = new Fixture();

		fixture.callPost(SpringMvcControllerTestSupport.params("account", "admin", "password", "wrong"));

		Assert.assertEquals("/cat/mvc/vue/s/login?error=biz.login", fixture.state.redirect);
	}

	@Test
	public void shouldRejectIncompleteLoginInput() throws Exception {
		Map<String, String> missingAccount = new HashMap<String, String>();

		missingAccount.put("password", "secret");

		Fixture fixture1 = new Fixture();

		fixture1.callPost(missingAccount);
		Assert.assertEquals(0, fixture1.signinService.m_signinCount);
		Assert.assertEquals("/cat/mvc/vue/s/login?error=biz.login", fixture1.state.redirect);

		Fixture fixture2 = new Fixture();

		fixture2.callPost(SpringMvcControllerTestSupport.params("account", "", "password", "secret"));
		Assert.assertEquals(0, fixture2.signinService.m_signinCount);
		Assert.assertEquals("/cat/mvc/vue/s/login?error=biz.login", fixture2.state.redirect);

		Fixture fixture3 = new Fixture();

		fixture3.callPost(SpringMvcControllerTestSupport.params("account", "admin"));
		Assert.assertEquals(0, fixture3.signinService.m_signinCount);
		Assert.assertEquals("/cat/mvc/vue/s/login?error=biz.login", fixture3.state.redirect);
	}
}
