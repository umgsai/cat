package com.dianping.cat.consumer.dependency.model.entity;

import static com.dianping.cat.consumer.dependency.model.Constants.ATTR_DOMAIN;
import static com.dianping.cat.consumer.dependency.model.Constants.ENTITY_DEPENDENCY_REPORT;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import com.dianping.cat.consumer.dependency.model.BaseEntity;
import com.dianping.cat.consumer.dependency.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class DependencyReport extends BaseEntity<DependencyReport> {
   @Setter
   private String domain;

   @Setter
   private java.util.Date startTime;

   @Setter
   private java.util.Date endTime;

   private Map<Integer, Segment> segments = new LinkedHashMap<Integer, Segment>();

   private Set<String> domainNames = new LinkedHashSet<String>();

   public DependencyReport() {
   }

   public DependencyReport(String domain) {
      this.domain = domain;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitDependencyReport(this);
   }

   public DependencyReport addDomainName(String domainName) {
      domainNames.add(domainName);
      return this;
   }

   public DependencyReport addSegment(Segment segment) {
      segments.put(segment.getId(), segment);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof DependencyReport) {
         DependencyReport _o = (DependencyReport) obj;

         if (!equals(getDomain(), _o.getDomain())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public Segment findSegment(Integer id) {
      return segments.get(id);
   }

   public Segment findOrCreateSegment(Integer id) {
      Segment segment = segments.get(id);

      if (segment == null) {
         synchronized (segments) {
            segment = segments.get(id);

            if (segment == null) {
               segment = new Segment(id);
               segments.put(id, segment);
            }
         }
      }

      return segment;
   }

   public String getDomain() {
      return domain;
   }

   public Set<String> getDomainNames() {
      return domainNames;
   }

   public java.util.Date getEndTime() {
      return endTime;
   }

   public Map<Integer, Segment> getSegments() {
      return segments;
   }

   public java.util.Date getStartTime() {
      return startTime;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (domain == null ? 0 : domain.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(DependencyReport other) {
      assertAttributeEquals(other, ENTITY_DEPENDENCY_REPORT, ATTR_DOMAIN, domain, other.getDomain());

      if (other.getStartTime() != null) {
         startTime = other.getStartTime();
      }

      if (other.getEndTime() != null) {
         endTime = other.getEndTime();
      }
   }

   public Segment removeSegment(Integer id) {
      return segments.remove(id);
   }

}
