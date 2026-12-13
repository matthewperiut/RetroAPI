package argo.jdom;

import argo.saj.JsonListener;
import java.util.Stack;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.unmapped.C_30782412;

@Environment(EnvType.CLIENT)
final class JsonListenerToJdomAdapter implements JsonListener {
	private final Stack<C_30782412> stack = new Stack<>();
	private JsonNodeBuilder root;

	JsonRootNode getDocument() {
		return (JsonRootNode)this.root.build();
	}

	@Override
	public void startDocument() {
	}

	@Override
	public void endDocument() {
	}

	@Override
	public void startArray() {
		final JsonArrayNodeBuilder jsonArrayNodeBuilder = JsonNodeBuilders.anArrayBuilder();
		this.addRootNode(jsonArrayNodeBuilder);
		this.stack.push(new C_30782412() {
			@Override
			public void m_41055182(JsonNodeBuilder jsonNodeBuilder) {
				jsonArrayNodeBuilder.withElement(jsonNodeBuilder);
			}

			@Override
			public void m_38221469(JsonFieldBuilder jsonFieldBuilder) {
				throw new RuntimeException("Coding failure in Argo:  Attempt to add a field to an array.");
			}
		});
	}

	@Override
	public void endArray() {
		this.stack.pop();
	}

	@Override
	public void startObject() {
		final JsonObjectNodeBuilder jsonObjectNodeBuilder = JsonNodeBuilders.anObjectBuilder();
		this.addRootNode(jsonObjectNodeBuilder);
		this.stack.push(new C_30782412() {
			@Override
			public void m_41055182(JsonNodeBuilder jsonNodeBuilder) {
				throw new RuntimeException("Coding failure in Argo:  Attempt to add a node to an object.");
			}

			@Override
			public void m_38221469(JsonFieldBuilder jsonFieldBuilder) {
				jsonObjectNodeBuilder.withField(jsonFieldBuilder);
			}
		});
	}

	@Override
	public void endObject() {
		this.stack.pop();
	}

	@Override
	public void startField(String string) {
		final JsonFieldBuilder jsonFieldBuilder = JsonFieldBuilder.aJsonFieldBuilder().withKey(JsonNodeBuilders.aStringBuilder(string));
		this.stack.peek().m_38221469(jsonFieldBuilder);
		this.stack.push(new C_30782412() {
			@Override
			public void m_41055182(JsonNodeBuilder jsonNodeBuilder) {
				jsonFieldBuilder.withValue(jsonNodeBuilder);
			}

			@Override
			public void m_38221469(JsonFieldBuilder jsonFieldBuilder) {
				throw new RuntimeException("Coding failure in Argo:  Attempt to add a field to a field.");
			}
		});
	}

	@Override
	public void endField() {
		this.stack.pop();
	}

	@Override
	public void numberValue(String string) {
		this.addValue(JsonNodeBuilders.aNumberBuilder(string));
	}

	@Override
	public void trueValue() {
		this.addValue(JsonNodeBuilders.aTrueBuilder());
	}

	@Override
	public void stringValue(String string) {
		this.addValue(JsonNodeBuilders.aStringBuilder(string));
	}

	@Override
	public void falseValue() {
		this.addValue(JsonNodeBuilders.aFalseBuilder());
	}

	@Override
	public void nullValue() {
		this.addValue(JsonNodeBuilders.aNullBuilder());
	}

	private void addRootNode(JsonNodeBuilder jsonNodeBuilder) {
		if (this.root == null) {
			this.root = jsonNodeBuilder;
		} else {
			this.addValue(jsonNodeBuilder);
		}
	}

	private void addValue(JsonNodeBuilder jsonNodeBuilder) {
		this.stack.peek().m_41055182(jsonNodeBuilder);
	}
}
