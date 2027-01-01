package com.dianping.cat.component.factory;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.dianping.cat.component.ComponentContext.InstantiationStrategy;
import com.dianping.cat.component.ComponentException;
import com.dianping.cat.component.lifecycle.Disposable;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public abstract class ComponentFactorySupport implements RoleHintedComponentFactory, Disposable {
	private Map<ComponentKey, ComponentBuilder<?>> singletonBuilders = new HashMap<>();

	private Map<ComponentKey, ComponentBuilder<?>> prototypeBuilders = new HashMap<>();

	private Map<Class<?>, List<String>> roleHints = new HashMap<>();

	public ComponentFactorySupport() {
		defineComponents();
	}

	@Override
	public Object create(Class<?> role) {
		ComponentKey key = ComponentKey.of(role);
		ComponentBuilder<?> singleton = singletonBuilders.get(key);

		if (singleton != null) {
			return singleton.build();
		}

		ComponentBuilder<?> prototype = prototypeBuilders.get(key);

		if (prototype != null) {
			return prototype.build();
		}

		return null;
	}

	@Override
	public Object create(Class<?> role, String roleHint) {
		ComponentKey key = ComponentKey.of(role, roleHint);
		ComponentBuilder<?> singleton = singletonBuilders.get(key);

		if (singleton != null) {
			return singleton.build();
		}

		ComponentBuilder<?> prototype = prototypeBuilders.get(key);

		if (prototype != null) {
			return prototype.build();
		}

		return null;
	}

	protected abstract void defineComponents();

	@Override
	public void dispose() {
		roleHints.clear();
		singletonBuilders.clear();
		prototypeBuilders.clear();
	}

	@Override
	public InstantiationStrategy getInstantiationStrategy(Class<?> role) {
		ComponentKey key = ComponentKey.of(role);

		if (singletonBuilders.containsKey(key)) {
			return InstantiationStrategy.SINGLETON;
		} else if (prototypeBuilders.containsKey(key)) {
			return InstantiationStrategy.PROTOTYPE;
		} else {
			return null;
		}
	}

	@Override
	public InstantiationStrategy getInstantiationStrategy(Class<?> role, String roleHint) {
		ComponentKey key = ComponentKey.of(role, roleHint);

		if (singletonBuilders.containsKey(key)) {
			return InstantiationStrategy.SINGLETON;
		} else if (prototypeBuilders.containsKey(key)) {
			return InstantiationStrategy.PROTOTYPE;
		} else {
			return null;
		}
	}

	@Override
	public List<String> getRoleHints(Class<?> role) {
		return roleHints.get(role);
	}

	protected <T> ComponentBuilder<T> prototypeOf(Class<T> role) {
		ComponentBuilder<T> builder = new ComponentBuilder<T>(role);

		prototypeBuilders.put(ComponentKey.of(role), builder);
		return builder;
	}

	protected <T> ComponentBuilder<T> prototypeOf(Class<T> role, String roleHint) {
		ComponentBuilder<T> builder = new ComponentBuilder<T>(role).hint(roleHint);

		prototypeBuilders.put(ComponentKey.of(role, roleHint), builder);
		return builder;
	}

	protected <T> ComponentBuilder<T> singletonOf(Class<T> role) {
		return singletonOf(role, null);
	}

	protected <T> ComponentBuilder<T> singletonOf(Class<T> role, String roleHint) {
		if (roleHint == null) {
			roleHint = ComponentKey.DEFAULT;
		}

		ComponentBuilder<T> builder = new ComponentBuilder<T>(role).hint(roleHint);
		List<String> roleHints = this.roleHints.get(role);

		if (roleHints == null) {
			roleHints = new ArrayList<>();
			this.roleHints.put(role, roleHints);
		}

		if (!roleHints.contains(roleHint)) {
			roleHints.add(roleHint);
		}

		singletonBuilders.put(ComponentKey.of(role, roleHint), builder);
		return builder;
	}

	protected class ComponentBuilder<T> {
		private Class<T> role;

		private String roleHint;

		private Class<? extends T> implementationClass;

		private T component;

		private ComponentBuilder(Class<T> role) {
			this.role = role;
		}

		public Object build() {
			if (component != null) {
				return component;
			} else if (implementationClass != null) {
				try {
					return implementationClass.getDeclaredConstructor().newInstance();
				} catch (Exception e) {
					log.warn("ComponentBuilder.build failed.", e);
					throw new ComponentException(e, "Error when creating new instance(%s:%s) from %s. %s", role.getName(),
					      roleHint, implementationClass, e);
				}
			}

			try {
				return role.getDeclaredConstructor().newInstance();
			} catch (Exception e) {
				log.warn("ComponentBuilder.build failed.", e);
				throw new ComponentException(e, "Error when creating new instance(%s:%s) from %s. %s", role.getName(),
				      roleHint, role, e);
			}
		}

		public ComponentBuilder<T> by(Class<? extends T> implementationClass) {
			this.implementationClass = implementationClass;
			return this;
		}

		public void by(T component) {
			this.component = component;
		}

		public ComponentBuilder<T> hint(String roleHint) {
			this.roleHint = roleHint;
			return this;
		}
	}

	protected static class ComponentKey {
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
}
