package paulscode.sound;

import java.lang.reflect.InvocationTargetException;
import java.util.LinkedList;
import java.util.ListIterator;
import java.util.Locale;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;

@Environment(EnvType.CLIENT)
public class SoundSystemConfig {
	public static final Object THREAD_SYNC = new Object();
	public static final int TYPE_NORMAL = 0;
	public static final int TYPE_STREAMING = 1;
	public static final int ATTENUATION_NONE = 0;
	public static final int ATTENUATION_ROLLOFF = 1;
	public static final int ATTENUATION_LINEAR = 2;
	public static final String EXTENSION_MIDI = ".*[mM][iI][dD][iI]?$";
	public static final String PREFIX_URL = "^[hH][tT][tT][pP]://.*";
	private static SoundSystemLogger logger = null;
	private static LinkedList libraries;
	private static LinkedList codecs = null;
	private static int numberNormalChannels = 28;
	private static int numberStreamingChannels = 4;
	private static float masterGain = 1.0F;
	private static int defaultAttenuationModel = 1;
	private static float defaultRolloffFactor = 0.03F;
	private static float defaultFadeDistance = 1000.0F;
	private static String soundFilesPackage = "Sounds/";
	private static int streamingBufferSize = 131072;
	private static int numberStreamingBuffers = 3;
	private static int maxFileSize = 268435456;
	private static int fileChunkSize = 1048576;
	private static boolean midiCodec = false;

	public static void addLibrary(Class class_) {
		if (class_ == null) {
			throw new SoundSystemException("Parameter null in method 'addLibrary'", 2);
		}

		if (!Library.class.isAssignableFrom(class_)) {
			throw new SoundSystemException("The specified class does not extend class 'Library' in method 'addLibrary'");
		}

		if (libraries == null) {
			libraries = new LinkedList();
		}

		if (!libraries.contains(class_)) {
			libraries.add(class_);
		}
	}

	public static void removeLibrary(Class class_) {
		if (libraries != null && class_ != null) {
			libraries.remove(class_);
		}
	}

	public static LinkedList getLibraries() {
		return libraries;
	}

	public static boolean libraryCompatible(Class class_) {
		if (class_ == null) {
			errorMessage("Parameter 'libraryClass' null in method'librayCompatible'");
			return false;
		} else if (!Library.class.isAssignableFrom(class_)) {
			errorMessage("The specified class does not extend class 'Library' in method 'libraryCompatible'");
			return false;
		} else {
			Object object = runMethod(class_, "libraryCompatible", new Class[0], new Object[0]);
			if (object == null) {
				errorMessage("Method 'Library.libraryCompatible' returned 'null' in method 'libraryCompatible'");
				return false;
			} else {
				return (Boolean)object;
			}
		}
	}

	public static String getLibraryTitle(Class class_) {
		if (class_ == null) {
			errorMessage("Parameter 'libraryClass' null in method'getLibrayTitle'");
			return null;
		} else if (!Library.class.isAssignableFrom(class_)) {
			errorMessage("The specified class does not extend class 'Library' in method 'getLibraryTitle'");
			return null;
		} else {
			Object object = runMethod(class_, "getTitle", new Class[0], new Object[0]);
			if (object == null) {
				errorMessage("Method 'Library.getTitle' returned 'null' in method 'getLibraryTitle'");
				return null;
			} else {
				return (String)object;
			}
		}
	}

	public static String getLibraryDescription(Class class_) {
		if (class_ == null) {
			errorMessage("Parameter 'libraryClass' null in method'getLibrayDescription'");
			return null;
		} else if (!Library.class.isAssignableFrom(class_)) {
			errorMessage("The specified class does not extend class 'Library' in method 'getLibraryDescription'");
			return null;
		} else {
			Object object = runMethod(class_, "getDescription", new Class[0], new Object[0]);
			if (object == null) {
				errorMessage("Method 'Library.getDescription' returned 'null' in method 'getLibraryDescription'");
				return null;
			} else {
				return (String)object;
			}
		}
	}

	public static void setLogger(SoundSystemLogger soundSystemLogger) {
		logger = soundSystemLogger;
	}

	public static SoundSystemLogger getLogger() {
		return logger;
	}

	public static synchronized void setNumberNormalChannels(int i) {
		numberNormalChannels = i;
	}

	public static synchronized int getNumberNormalChannels() {
		return numberNormalChannels;
	}

	public static synchronized void setNumberStreamingChannels(int i) {
		numberStreamingChannels = i;
	}

	public static synchronized int getNumberStreamingChannels() {
		return numberStreamingChannels;
	}

	public static synchronized void setMasterGain(float f) {
		masterGain = f;
	}

	public static synchronized float getMasterGain() {
		return masterGain;
	}

	public static synchronized void setDefaultAttenuation(int i) {
		defaultAttenuationModel = i;
	}

	public static synchronized int getDefaultAttenuation() {
		return defaultAttenuationModel;
	}

	public static synchronized void setDefaultRolloff(float f) {
		defaultRolloffFactor = f;
	}

	public static synchronized float getDefaultRolloff() {
		return defaultRolloffFactor;
	}

	public static synchronized void setDefaultFadeDistance(float f) {
		defaultFadeDistance = f;
	}

	public static synchronized float getDefaultFadeDistance() {
		return defaultFadeDistance;
	}

	public static synchronized void setSoundFilesPackage(String string) {
		soundFilesPackage = string;
	}

	public static synchronized String getSoundFilesPackage() {
		return soundFilesPackage;
	}

	public static synchronized void setStreamingBufferSize(int i) {
		streamingBufferSize = i;
	}

	public static synchronized int getStreamingBufferSize() {
		return streamingBufferSize;
	}

	public static synchronized void setNumberStreamingBuffers(int i) {
		numberStreamingBuffers = i;
	}

	public static synchronized int getNumberStreamingBuffers() {
		return numberStreamingBuffers;
	}

	public static synchronized void setMaxFileSize(int i) {
		maxFileSize = i;
	}

	public static synchronized int getMaxFileSize() {
		return maxFileSize;
	}

	public static synchronized void setFileChunkSize(int i) {
		fileChunkSize = i;
	}

	public static synchronized int getFileChunkSize() {
		return fileChunkSize;
	}

	public static synchronized void setCodec(String string, Class class_) {
		if (string == null) {
			throw new SoundSystemException("Parameter 'extension' null in method 'setCodec'.", 2);
		}

		if (class_ == null) {
			throw new SoundSystemException("Parameter 'iCodecClass' null in method 'setCodec'.", 2);
		}

		if (!ICodec.class.isAssignableFrom(class_)) {
			throw new SoundSystemException("The specified class does not implement interface 'ICodec' in method 'setCodec'", 3);
		}

		if (codecs == null) {
			codecs = new LinkedList();
		}

		ListIterator listIterator = codecs.listIterator();

		while (listIterator.hasNext()) {
			SoundSystemConfig.Codec codec = (SoundSystemConfig.Codec)listIterator.next();
			if (string.matches(codec.extensionRegX)) {
				listIterator.remove();
			}
		}

		codecs.add(new SoundSystemConfig.Codec(string, class_));
		if (string.matches(".*[mM][iI][dD][iI]?$")) {
			midiCodec = true;
		}
	}

	public static synchronized ICodec getCodec(String string) {
		if (codecs == null) {
			return null;
		}

		for (SoundSystemConfig.Codec codec : codecs) {
			if (string.matches(codec.extensionRegX)) {
				return codec.getInstance();
			}
		}

		return null;
	}

	public static boolean midiCodec() {
		return midiCodec;
	}

	private static void errorMessage(String string) {
		if (logger != null) {
			logger.errorMessage("SoundSystemConfig", string, 0);
		}
	}

	private static Object runMethod(Class class_, String string, Class[] classs, Object[] objects) {
		Object object4 = null;

		try {
			object4 = class_.getMethod(string, classs);
		} catch (NoSuchMethodException noSuchMethodException) {
			errorMessage("NoSuchMethodException thrown when attempting to call method '" + string + "' in " + "method 'runMethod'");
			return null;
		} catch (SecurityException securityException) {
			errorMessage("Access denied when attempting to call method '" + string + "' in method 'runMethod'");
			return null;
		} catch (NullPointerException nullPointerException8) {
			errorMessage("NullPointerException thrown when attempting to call method '" + string + "' in " + "method 'runMethod'");
			return null;
		}

		if (object4 == null) {
			errorMessage("Method '" + string + "' not found for the class " + "specified in method 'runMethod'");
			return null;
		}

		Object object9 = null;

		try {
			return object4.invoke(null, objects);
		} catch (IllegalAccessException illegalAccessException) {
			errorMessage("IllegalAccessException thrown when attempting to invoke method '" + string + "' in " + "method 'runMethod'");
			return null;
		} catch (IllegalArgumentException illegalArgumentException) {
			errorMessage("IllegalArgumentException thrown when attempting to invoke method '" + string + "' in " + "method 'runMethod'");
			return null;
		} catch (InvocationTargetException invocationTargetException) {
			errorMessage("InvocationTargetException thrown while attempting to invoke method 'Library.getTitle' in method 'getLibraryTitle'");
			return null;
		} catch (NullPointerException nullPointerException14) {
			errorMessage("NullPointerException thrown when attempting to invoke method '" + string + "' in " + "method 'runMethod'");
			return null;
		} catch (ExceptionInInitializerError exceptionInInitializerError) {
			errorMessage("ExceptionInInitializerError thrown when attempting to invoke method '" + string + "' in " + "method 'runMethod'");
			return null;
		}
	}

	@Environment(EnvType.CLIENT)
	static class Codec {
		public String extensionRegX = "";
		public Class iCodecClass;

		public Codec(String string, Class class_) {
			if (string != null && string.length() > 0) {
				this.extensionRegX = ".*";

				for (int i = 0; i < string.length(); i++) {
					String string3 = string.substring(i, i + 1);
					this.extensionRegX = this.extensionRegX + "[" + string3.toLowerCase(Locale.ENGLISH) + string3.toUpperCase(Locale.ENGLISH) + "]";
				}

				this.extensionRegX = this.extensionRegX + "$";
			}

			this.iCodecClass = class_;
		}

		public ICodec getInstance() {
			if (this.iCodecClass == null) {
				return null;
			}

			Object object1 = null;

			try {
				object1 = this.iCodecClass.newInstance();
			} catch (InstantiationException instantiationException) {
				this.instantiationErrorMessage();
				return null;
			} catch (IllegalAccessException illegalAccessException) {
				this.instantiationErrorMessage();
				return null;
			} catch (ExceptionInInitializerError exceptionInInitializerError) {
				this.instantiationErrorMessage();
				return null;
			} catch (SecurityException securityException) {
				this.instantiationErrorMessage();
				return null;
			}

			if (object1 == null) {
				this.instantiationErrorMessage();
				return null;
			} else {
				return (ICodec)object1;
			}
		}

		private void instantiationErrorMessage() {
			SoundSystemConfig.errorMessage(
				"Unrecognized ICodec implementation in method 'getInstance'.  Ensure that the implementing class has one public, parameterless constructor."
			);
		}
	}
}
