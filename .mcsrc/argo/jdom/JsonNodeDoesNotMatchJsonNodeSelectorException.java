package argo.jdom;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class JsonNodeDoesNotMatchJsonNodeSelectorException extends IllegalArgumentException {
	JsonNodeDoesNotMatchJsonNodeSelectorException(String string) {
		super(string);
	}
}
