package Evelyn.client.mod.modules.impl.render.knife;

import java.util.List;
import java.util.Map;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.ModelPart.Cube;

public interface KnifePart {
   List<Cube> evelyn$cubes();

   Map<String, ModelPart> evelyn$children();
}
