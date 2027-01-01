package com.dianping.cat.home.dependency.graph.transform;

import java.util.Stack;

import com.dianping.cat.home.dependency.graph.IEntity;
import com.dianping.cat.home.dependency.graph.IVisitor;
import com.dianping.cat.home.dependency.graph.entity.TopologyEdge;
import com.dianping.cat.home.dependency.graph.entity.TopologyGraph;
import com.dianping.cat.home.dependency.graph.entity.TopologyNode;

public class DefaultMerger implements IVisitor {

   private Stack<Object> objs = new Stack<Object>();

   private TopologyGraph topologyGraph;

   public DefaultMerger() {
   }

   public DefaultMerger(TopologyGraph topologyGraph) {
      this.topologyGraph = topologyGraph;
      objs.push(topologyGraph);
   }

   public TopologyGraph getTopologyGraph() {
      return topologyGraph;
   }

   protected Stack<Object> getObjects() {
      return objs;
   }

   public <T> void merge(IEntity<T> to, IEntity<T> from) {
      objs.push(to);
      from.accept(this);
      objs.pop();
   }

   protected void mergeTopologyEdge(TopologyEdge to, TopologyEdge from) {
      to.mergeAttributes(from);
   }

   protected void mergeTopologyGraph(TopologyGraph to, TopologyGraph from) {
      to.mergeAttributes(from);
   }

   protected void mergeTopologyNode(TopologyNode to, TopologyNode from) {
      to.mergeAttributes(from);
   }

   @Override
   public void visitTopologyEdge(TopologyEdge from) {
      TopologyEdge to = (TopologyEdge) objs.peek();

      mergeTopologyEdge(to, from);
      visitTopologyEdgeChildren(to, from);
   }

   protected void visitTopologyEdgeChildren(TopologyEdge to, TopologyEdge from) {
   }

   @Override
   public void visitTopologyGraph(TopologyGraph from) {
      TopologyGraph to = (TopologyGraph) objs.peek();

      mergeTopologyGraph(to, from);
      visitTopologyGraphChildren(to, from);
   }

   protected void visitTopologyGraphChildren(TopologyGraph to, TopologyGraph from) {
      for (TopologyNode source : from.getNodes().values()) {
         TopologyNode target = to.findTopologyNode(source.getId());

         if (target == null) {
            target = new TopologyNode(source.getId());
            to.addTopologyNode(target);
         }

         objs.push(target);
         source.accept(this);
         objs.pop();
      }

      for (TopologyEdge source : from.getEdges().values()) {
         TopologyEdge target = to.findTopologyEdge(source.getKey());

         if (target == null) {
            target = new TopologyEdge(source.getKey());
            to.addTopologyEdge(target);
         }

         objs.push(target);
         source.accept(this);
         objs.pop();
      }
   }

   @Override
   public void visitTopologyNode(TopologyNode from) {
      TopologyNode to = (TopologyNode) objs.peek();

      mergeTopologyNode(to, from);
      visitTopologyNodeChildren(to, from);
   }

   protected void visitTopologyNodeChildren(TopologyNode to, TopologyNode from) {
   }
}
