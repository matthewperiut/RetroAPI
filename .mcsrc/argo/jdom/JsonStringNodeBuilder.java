package argo.jdom;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class JsonStringNodeBuilder implements JsonNodeBuilder {
	private final String value;

	JsonStringNodeBuilder(String string) {
		this.value = string;
	}

	public JsonStringNode build() {
		return JsonNodeFactories.string(this.value);
	}
}
