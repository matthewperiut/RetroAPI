package argo.jdom;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
final class JsonNumberNodeBuilder implements JsonNodeBuilder {
	private final JsonNode value;

	JsonNumberNodeBuilder(String string) {
		this.value = JsonNodeFactories.number(string);
	}

	@Override
	public JsonNode build() {
		return this.value;
	}
}
