package argo.format;

import argo.jdom.JsonNode;
import argo.jdom.JsonRootNode;
import argo.jdom.JsonStringNode;
import java.io.IOException;
import java.io.StringWriter;
import java.io.Writer;
import java.util.TreeSet;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.unmapped.C_73364496;

@Environment(EnvType.CLIENT)
public final class CompactJsonFormatter implements JsonFormatter {
	@Override
	public String format(JsonRootNode jsonRootNode) {
		StringWriter stringWriter = new StringWriter();

		try {
			this.format(jsonRootNode, stringWriter);
		} catch (IOException iOException) {
			throw new RuntimeException("Coding failure in Argo:  StringWriter gave an IOException", iOException);
		}

		return stringWriter.toString();
	}

	public void format(JsonRootNode jsonRootNode, Writer writer) throws IOException {
		this.format((JsonNode)jsonRootNode, writer);
	}

	private void format(JsonNode jsonNode, Writer writer) throws IOException {
		int i = 1;
		switch (jsonNode.getType()) {
			case ARRAY:
				writer.append('[');

				for (JsonNode jsonNode6 : jsonNode.getElements()) {
					if (i == 0) {
						writer.append(',');
					}

					i = 0;
					this.format(jsonNode6, writer);
				}

				writer.append(']');
				break;
			case OBJECT:
				writer.append('{');

				for (JsonStringNode jsonStringNode : new TreeSet<>(jsonNode.getFields().keySet())) {
					if (i == 0) {
						writer.append(',');
					}

					i = 0;
					this.format(jsonStringNode, writer);
					writer.append(':');
					this.format(jsonNode.getFields().get(jsonStringNode), writer);
				}

				writer.append('}');
				break;
			case STRING:
				writer.append('"').append(new C_73364496(jsonNode.getText()).toString()).append('"');
				break;
			case NUMBER:
				writer.append(jsonNode.getText());
				break;
			case FALSE:
				writer.append("false");
				break;
			case TRUE:
				writer.append("true");
				break;
			case NULL:
				writer.append("null");
				break;
			default:
				throw new RuntimeException("Coding failure in Argo:  Attempt to format a JsonNode of unknown type [" + jsonNode.getType() + "];");
		}
	}
}
