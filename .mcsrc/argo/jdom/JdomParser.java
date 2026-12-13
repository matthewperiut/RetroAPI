package argo.jdom;

import argo.saj.InvalidSyntaxException;
import argo.saj.SajParser;
import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public final class JdomParser {
	public JsonRootNode parse(Reader reader) throws IOException, InvalidSyntaxException {
		JsonListenerToJdomAdapter jsonListenerToJdomAdapter = new JsonListenerToJdomAdapter();
		new SajParser().parse(reader, jsonListenerToJdomAdapter);
		return jsonListenerToJdomAdapter.getDocument();
	}

	public JsonRootNode parse(String string) throws InvalidSyntaxException {
		try {
			return this.parse(new StringReader(string));
		} catch (IOException iOException) {
			throw new RuntimeException("Coding failure in Argo:  StringWriter gave an IOException", iOException);
		}
	}
}
