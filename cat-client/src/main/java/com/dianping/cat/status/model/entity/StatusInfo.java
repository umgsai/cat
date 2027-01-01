package com.dianping.cat.status.model.entity;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.status.model.BaseEntity;
import com.dianping.cat.status.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class StatusInfo extends BaseEntity<StatusInfo> {
   @Setter
   private java.util.Date timestamp;

   @Setter
   private RuntimeInfo runtime;

   @Setter
   private OsInfo os;

   @Setter
   private DiskInfo disk;

   @Setter
   private MemoryInfo memory;

   @Setter
   private ThreadsInfo thread;

   @Setter
   private MessageInfo message;

   private Map<String, Extension> extensions = new LinkedHashMap<String, Extension>();

   public StatusInfo() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitStatus(this);
   }

   public StatusInfo addExtension(Extension extension) {
      extensions.put(extension.getId(), extension);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof StatusInfo) {
         StatusInfo _o = (StatusInfo) obj;

         if (!equals(getTimestamp(), _o.getTimestamp())) {
            return false;
         }

         if (!equals(getRuntime(), _o.getRuntime())) {
            return false;
         }

         if (!equals(getOs(), _o.getOs())) {
            return false;
         }

         if (!equals(getDisk(), _o.getDisk())) {
            return false;
         }

         if (!equals(getMemory(), _o.getMemory())) {
            return false;
         }

         if (!equals(getThread(), _o.getThread())) {
            return false;
         }

         if (!equals(getMessage(), _o.getMessage())) {
            return false;
         }

         if (!equals(getExtensions(), _o.getExtensions())) {
            return false;
         }


         return true;
      }

      return false;
   }

   public Extension findExtension(String id) {
      return extensions.get(id);
   }

   public Extension findOrCreateExtension(String id) {
      Extension extension = extensions.get(id);

      if (extension == null) {
         synchronized (extensions) {
            extension = extensions.get(id);

            if (extension == null) {
               extension = new Extension(id);
               extensions.put(id, extension);
            }
         }
      }

      return extension;
   }

   public DiskInfo getDisk() {
      return disk;
   }

   public Map<String, Extension> getExtensions() {
      return extensions;
   }

   public MemoryInfo getMemory() {
      return memory;
   }

   public MessageInfo getMessage() {
      return message;
   }

   public OsInfo getOs() {
      return os;
   }

   public RuntimeInfo getRuntime() {
      return runtime;
   }

   public ThreadsInfo getThread() {
      return thread;
   }

   public java.util.Date getTimestamp() {
      return timestamp;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (timestamp == null ? 0 : timestamp.hashCode());
      hash = hash * 31 + (runtime == null ? 0 : runtime.hashCode());
      hash = hash * 31 + (os == null ? 0 : os.hashCode());
      hash = hash * 31 + (disk == null ? 0 : disk.hashCode());
      hash = hash * 31 + (memory == null ? 0 : memory.hashCode());
      hash = hash * 31 + (thread == null ? 0 : thread.hashCode());
      hash = hash * 31 + (message == null ? 0 : message.hashCode());
      hash = hash * 31 + (extensions == null ? 0 : extensions.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(StatusInfo other) {
      if (other.getTimestamp() != null) {
         timestamp = other.getTimestamp();
      }
   }

   public Extension removeExtension(String id) {
      return extensions.remove(id);
   }

}
