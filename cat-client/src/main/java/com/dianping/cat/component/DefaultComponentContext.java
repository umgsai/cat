package com.dianping.cat.component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

import com.dianping.cat.component.factory.ComponentFactory;
import com.dianping.cat.component.factory.ComponentFactorySupport;
import com.dianping.cat.component.factory.RoleHintedComponentFactory;
import com.dianping.cat.component.lifecycle.DefaultLogger;
import com.dianping.cat.component.lifecycle.Logger;
import com.dianping.cat.component.lifecycle.LoggerWrapper;

public class DefaultComponentContext implements ComponentContext {
	private ConcurrentMap<ComponentKey, Object> singletons = new ConcurrentHashMap<>();

	private List<ComponentFactory> factories = new ArrayList<>();

	private OverrideComponentFactory overrideFactory = new OverrideComponentFactory();

	private DefaultComponentLifecycle lifecycle;

	public DefaultComponentContext() {
		registerFactory(overrideFactory);
		registerFactory(new SystemComponentFactory());

		lifecycle = new DefaultComponentLifecycle(this);
	}

	@Override
	public void dispose() {
		for (Object component : singletons.values()) {
			lifecycle.onStop(component);
		}

		for (ComponentFactory factory : factories) {
			lifecycle.onStop(factory);
		}

		singletons.clear();
		factories.clear();
	}

	@SuppressWarnings("unchecked")
	@Override
	public final <T> T lookup(Class<T> role) {
		ComponentKey key = ComponentKey.of(role);
		Object component = singletons.get(key);

		if (component == null) {
			for (ComponentFactory factory : factories) {
				component = lookup(factory, key);

				if (component != null) {
					break;
				}
			}
		}

		if (component == null) {
			throw new ComponentException("InternalError: No component(%s) defined!", key);
		} else if (!role.isAssignableFrom(component.getClass())) {
			throw new ComponentException("InternalError: Component(%s) is not implementing %s!",
			      component.getClass().getName(), key.getRole().getName());
		}

		return (T) component;
	}

	private Object lookup(ComponentFactory factory, ComponentKey key) {
		InstantiationStrategy is = null;

		if (key.isDefault()) {
			is = factory.getInstantiationStrategy(key.getRole());
		} else if (factory instanceof RoleHintedComponentFactory) {
			is = ((RoleHintedComponentFactory) factory).getInstantiationStrategy(key.getRole(), key.getRoleHint());
		}

		if (is == null || is.isUnkown()) {
			return null;
		} else if (is.isPrototype()) { // per lookup, no instance cache
			Object component = null;

			if (key.isDefault()) {
				component = factory.create(key.getRole());
			} else if (factory instanceof RoleHintedComponentFactory) {
				component = ((RoleHintedComponentFactory) factory).create(key.getRole(), key.getRoleHint());
			}

			if (component != null) {
				lifecycle.onStart(component);
				return component;
			}
		} else if (is.isSingleton()) {
			Object component = null;

			if (key.isDefault()) {
				component = factory.create(key.getRole());
			} else if (factory instanceof RoleHintedComponentFactory) {
				component = ((RoleHintedComponentFactory) factory).create(key.getRole(), key.getRoleHint());
			}

			if (component != null) {
				Object comp;

				if ((comp = singletons.putIfAbsent(key, component)) == null) {
					comp = component;
					lifecycle.onStart(comp);
				}

				return comp;
			}
		}

		return null;
	}

	@Override
	public <T> List<T> lookupList(Class<T> role) {
		Map<String, T> components = lookupMap(role);

		return new ArrayList<T>(components.values());
	}

	@Override
	@SuppressWarnings("unchecked")
	public <T> Map<String, T> lookupMap(Class<T> role) {
		Map<String, Object> components = new LinkedHashMap<>();

		for (ComponentFactory factory : factories) {
			if (factory instanceof RoleHintedComponentFactory) {
				RoleHintedComponentFactory f = (RoleHintedComponentFactory) factory;
				List<String> roleHints = f.getRoleHints(role);

				if (roleHints != null) {
					for (String roleHint : roleHints) {
						if (!components.containsKey(roleHint)) {
							ComponentKey key = ComponentKey.of(role, roleHint);
							Object c = lookup(factory, key);

							if (c != null) {
								components.put(key.getRoleHint(), c);
							}
						}
					}
				}
			} else if (!components.containsKey(ComponentKey.DEFAULT)) {
				ComponentKey key = ComponentKey.of(role);
				Object c = lookup(factory, key);

				if (c != null) {
					components.put(key.getRoleHint(), c);
				}
			}
		}

		return (Map<String, T>) components;
	}

	public <T> void registerComponent(Class<T> role, String roleHint, T component) {
		ComponentKey key = ComponentKey.of(role, roleHint);
		Object old = singletons.remove(key);

		overrideFactory.addComponent(role, roleHint, component);

		// new Logger should reflect the existing LogEnabled component
		if (role == Logger.class && old instanceof LoggerWrapper) {
			((LoggerWrapper) old).setLogger((Logger) component);
		}
	}

	public <T> void registerComponent(Class<T> role, T component) {
		registerComponent(role, null, component);
	}

	@Override
	public void registerFactory(ComponentFactory factory) {
		if (!factories.contains(factory)) {
			factories.add(factory);
		}
	}

	private static class ComponentKey {
		public static final String DEFAULT = "default";

		private Class<?> role;

		private String roleHint;

		private ComponentKey(Class<?> role, String roleHint) {
			this.role = role;
			this.roleHint = roleHint;
		}

		public static ComponentKey of(Class<?> role) {
			return new ComponentKey(role, null);
		}

		public static ComponentKey of(Class<?> role, String roleHint) {
			return new ComponentKey(role, roleHint);
		}

		@Override
		public boolean equals(Object obj) {
			if (obj instanceof ComponentKey) {
				ComponentKey key = (ComponentKey) obj;

				if (key.role != role) {
					return false;
				}

				if (key.isDefault()) {
					return isDefault();
				} else {
					return key.roleHint.equals(roleHint);
				}
			}

			return false;
		}

		public Class<?> getRole() {
			return role;
		}

		public String getRoleHint() {
			if (roleHint == null) {
				return DEFAULT;
			} else {
				return roleHint;
			}
		}

		@Override
		public int hashCode() {
			int hash = 0;

			hash = 31 * hash + role.hashCode();
			hash = 31 * hash + (isDefault() ? 0 : roleHint.hashCode());

			return hash;
		}

		public boolean isDefault() {
			return roleHint == null || roleHint.equals(DEFAULT);
		}

		@Override
		public String toString() {
			if (isDefault()) {
				return role.getName();
			} else {
				return String.format("%s:%s", role.getName(), roleHint);
			}
		}
	}

	private static class OverrideComponentFactory extends ComponentFactorySupport {
		public <T> void addComponent(Class<T> role, String roleHint, T component) {
			singletonOf(role, roleHint).by(component);
		}

		@Override
		protected void defineComponents() {
			// nothing here
		}
	}

	private class SystemComponentFactory implements ComponentFactory {
		@Override
		public Object create(Class<?> role) {
			Object component = null;

			if (role == ComponentContext.class) {
				return DefaultComponentContext.this;
			} else if (role == ComponentLifecycle.class) {
				return lifecycle;
			} else if (role == Logger.class) {
				// wrap the logger so that it could be replaced
				component = new LoggerWrapper(new DefaultLogger());
			}

			return component;
		}

		@Override
		public InstantiationStrategy getInstantiationStrategy(Class<?> role) {
			return InstantiationStrategy.SINGLETON;
		}
	}
}
