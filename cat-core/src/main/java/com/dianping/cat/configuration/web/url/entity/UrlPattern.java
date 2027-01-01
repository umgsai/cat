package com.dianping.cat.configuration.web.url.entity;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.configuration.web.url.BaseEntity;
import com.dianping.cat.configuration.web.url.IVisitor;

public class UrlPattern extends BaseEntity<UrlPattern> {
   private Map<String, PatternItem> patternItems = new LinkedHashMap<String, PatternItem>();

   private Map<Integer, Code> codes = new LinkedHashMap<Integer, Code>();

   public UrlPattern() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitUrlPattern(this);
   }

   public UrlPattern addCode(Code code) {
      codes.put(code.getId(), code);
      return this;
   }

   public UrlPattern addPatternItem(PatternItem patternItem) {
      patternItems.put(patternItem.getName(), patternItem);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof UrlPattern) {
         UrlPattern _o = (UrlPattern) obj;

         if (!equals(getPatternItems(), _o.getPatternItems())) {
            return false;
         }

         if (!equals(getCodes(), _o.getCodes())) {
            return false;
         }


         return true;
      }

      return false;
   }

   public Code findCode(Integer id) {
      return codes.get(id);
   }

   public PatternItem findPatternItem(String name) {
      return patternItems.get(name);
   }

   public Code findOrCreateCode(Integer id) {
      Code code = codes.get(id);

      if (code == null) {
         synchronized (codes) {
            code = codes.get(id);

            if (code == null) {
               code = new Code(id);
               codes.put(id, code);
            }
         }
      }

      return code;
   }

   public PatternItem findOrCreatePatternItem(String name) {
      PatternItem patternItem = patternItems.get(name);

      if (patternItem == null) {
         synchronized (patternItems) {
            patternItem = patternItems.get(name);

            if (patternItem == null) {
               patternItem = new PatternItem(name);
               patternItems.put(name, patternItem);
            }
         }
      }

      return patternItem;
   }

   public Map<Integer, Code> getCodes() {
      return codes;
   }

   public Map<String, PatternItem> getPatternItems() {
      return patternItems;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (patternItems == null ? 0 : patternItems.hashCode());
      hash = hash * 31 + (codes == null ? 0 : codes.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(UrlPattern other) {
   }

   public Code removeCode(Integer id) {
      return codes.remove(id);
   }

   public PatternItem removePatternItem(String name) {
      return patternItems.remove(name);
   }

}
