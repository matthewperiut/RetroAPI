package argo.jdom;

import java.util.LinkedList;
import java.util.List;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class JsonArrayNodeBuilder implements JsonNodeBuilder {
	private final List<JsonNodeBuilder> elementBuilders = new LinkedList<>();

	JsonArrayNodeBuilder() {
	}

	public JsonArrayNodeBuilder withElement(JsonNodeBuilder jsonNodeBuilder) {
		this.elementBuilders.add(jsonNodeBuilder);
		return this;
	}

	public JsonRootNode build() {
		LinkedList linkedList = new LinkedList();

		for (JsonNodeBuilder jsonNodeBuilder : this.elementBuilders) {
			linkedList.add(jsonNodeBuilder.build());
		}

		return JsonNodeFactories.array(linkedList);
	}
}
