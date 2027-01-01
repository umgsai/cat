package com.dianping.cat.status.model.entity;

import com.dianping.cat.status.model.BaseEntity;
import com.dianping.cat.status.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class RuntimeInfo extends BaseEntity<RuntimeInfo> {
   @Setter
   private long startTime;

   @Setter
   private long upTime;

   @Setter
   private String javaVersion;

   @Setter
   private String userName;

   @Setter
   private String userDir;

   @Setter
   private String javaClasspath;

   public RuntimeInfo() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitRuntime(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof RuntimeInfo) {
         RuntimeInfo _o = (RuntimeInfo) obj;

         if (getStartTime() != _o.getStartTime()) {
            return false;
         }

         if (getUpTime() != _o.getUpTime()) {
            return false;
         }

         if (!equals(getJavaVersion(), _o.getJavaVersion())) {
            return false;
         }

         if (!equals(getUserName(), _o.getUserName())) {
            return false;
         }

         if (!equals(getUserDir(), _o.getUserDir())) {
            return false;
         }

         if (!equals(getJavaClasspath(), _o.getJavaClasspath())) {
            return false;
         }


         return true;
      }

      return false;
   }

   public String getJavaClasspath() {
      return javaClasspath;
   }

   public String getJavaVersion() {
      return javaVersion;
   }

   public long getStartTime() {
      return startTime;
   }

   public long getUpTime() {
      return upTime;
   }

   public String getUserDir() {
      return userDir;
   }

   public String getUserName() {
      return userName;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (int) (startTime ^ (startTime >>> 32));
      hash = hash * 31 + (int) (upTime ^ (upTime >>> 32));
      hash = hash * 31 + (javaVersion == null ? 0 : javaVersion.hashCode());
      hash = hash * 31 + (userName == null ? 0 : userName.hashCode());
      hash = hash * 31 + (userDir == null ? 0 : userDir.hashCode());
      hash = hash * 31 + (javaClasspath == null ? 0 : javaClasspath.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(RuntimeInfo other) {
      startTime = other.getStartTime();

      upTime = other.getUpTime();

      if (other.getJavaVersion() != null) {
         javaVersion = other.getJavaVersion();
      }

      if (other.getUserName() != null) {
         userName = other.getUserName();
      }
   }

}
