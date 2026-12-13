package argo.jdom;

import java.util.HashMap;
import java.util.LinkedList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class JsonObjectNodeBuilder implements JsonNodeBuilder {
	private final List<JsonFieldBuilder> fieldBuilders = new LinkedList<>();

	JsonObjectNodeBuilder() {
	}

	public JsonObjectNodeBuilder withField(JsonFieldBuilder jsonFieldBuilder) {
		this.fieldBuilders.add(jsonFieldBuilder);
		return this;
	}

	public JsonRootNode build() {
		return JsonNodeFactories.object(new HashMap<JsonStringNode, JsonNode>() {
			{
				for (JsonFieldBuilder jsonFieldBuilder : JsonObjectNodeBuilder.this.fieldBuilders) {
					hashMap0.put(jsonFieldBuilder.buildKey(), jsonFieldBuilder.buildValue());
				}
			}
		});
	}
}
