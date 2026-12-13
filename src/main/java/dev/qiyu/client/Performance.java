package dev.qiyu.client;

import java.util.List;
import net.minecraft.client.renderer.WorldRenderer;
import net.minecraft.entity.EntityLivingBase;
import static dev.qiyu.client.Option.*;

final class Performance {
    static int particles,remaining;
    static void rebuild(List<WorldRenderer> queue,EntityLivingBase eye,boolean visibleOnly) {
        while (remaining>0 && !queue.isEmpty()) {
            int best=-1;
            float cost=Float.POSITIVE_INFINITY;
            for (int i=queue.size()-1;i>=0;i--) {
                WorldRenderer w=queue.get(i);
                if (w==null || !w.needsUpdate) {
                    int end=queue.size()-1;
                    if (i!=end) queue.set(i,queue.get(end));
                    if (best==end) best=i;
                    queue.remove(end);
                    continue;
                }
                if (visibleOnly && !w.isInFrustum) continue;
                float distance=w.distanceToEntitySquared(eye)+(w.isInFrustum?0:1e8f);
                if (distance<cost) { best=i; cost=distance; }
            }
            if (best<0) break;
            WorldRenderer selected=queue.get(best);
            queue.set(best,queue.get(queue.size()-1));
            queue.remove(queue.size()-1);
            selected.updateRenderer(eye);
            selected.needsUpdate=false;
            remaining--;
        }
    }
}
