package paulscode.sound;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class SoundSystemLogger {
	public void message(String string, int i) {
		String string4 = "";

		for (int i5 = 0; i5 < i; i5++) {
			string4 = string4 + "    ";
		}

		String string3 = string4 + string;
		System.out.println(string3);
	}

	public void importantMessage(String string, int i) {
		String string4 = "";

		for (int i5 = 0; i5 < i; i5++) {
			string4 = string4 + "    ";
		}

		String string3 = string4 + string;
		System.out.println(string3);
	}

	public boolean errorCheck(boolean bl, String string, String string2, int i) {
		if (bl) {
			this.errorMessage(string, string2, i);
		}

		return (boolean)bl;
	}

	public void errorMessage(String string, String string2, int i) {
		String string6 = "";

		for (int i7 = 0; i7 < i; i7++) {
			string6 = string6 + "    ";
		}

		String string4 = string6 + "Error in class '" + string + "'";
		String string5 = "    " + string6 + string2;
		System.out.println(string4);
		System.out.println(string5);
	}

	public void printStackTrace(Exception exception, int i) {
		this.printExceptionMessage(exception, i);
		this.importantMessage("STACK TRACE:", i);
		if (exception != null) {
			StackTraceElement[] stackTraceElements = exception.getStackTrace();
			if (stackTraceElements != null) {
				for (int i5 = 0; i5 < stackTraceElements.length; i5++) {
					StackTraceElement stackTraceElement = stackTraceElements[i5];
					if (stackTraceElement != null) {
						this.message(stackTraceElement.toString(), i + 1);
					}
				}
			}
		}
	}

	public void printExceptionMessage(Exception exception, int i) {
		this.importantMessage("ERROR MESSAGE:", i);
		if (exception.getMessage() == null) {
			this.message("(none)", i + 1);
		} else {
			this.message(exception.getMessage(), i + 1);
		}
	}
}
