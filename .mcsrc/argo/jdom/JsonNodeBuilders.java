package argo.jdom;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class JsonNodeBuilders {
	private JsonNodeBuilders() {
	}

	public static JsonNodeBuilder aNullBuilder() {
		return new JsonNodeBuilder() {
			@Override
			public JsonNode build() {
				return JsonNodeFactories.nullNode();
			}
		};
	}

	public static JsonNodeBuilder aTrueBuilder() {
		return new JsonNodeBuilder() {
			@Override
			public JsonNode build() {
				return JsonNodeFactories.trueNode();
			}
		};
	}

	public static JsonNodeBuilder aFalseBuilder() {
		return new JsonNodeBuilder() {
			@Override
			public JsonNode build() {
				return JsonNodeFactories.falseNode();
			}
		};
	}

	public static JsonNodeBuilder aNumberBuilder(String string) {
		return new JsonNumberNodeBuilder(string);
	}

	public static JsonStringNodeBuilder aStringBuilder(String string) {
		return new JsonStringNodeBuilder(string);
	}

	public static JsonObjectNodeBuilder anObjectBuilder() {
		return new JsonObjectNodeBuilder();
	}

	public static JsonArrayNodeBuilder anArrayBuilder() {
		return new JsonArrayNodeBuilder();
	}
}
