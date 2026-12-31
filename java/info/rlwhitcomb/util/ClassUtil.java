/*
 * The MIT License (MIT)
 *
 * Copyright (c) 2012-2014,2016-2018,2020-2026 Roger L. Whitcomb.
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 *
 *	Class / reflection-related utility methods.
 *
 * History:
 *  30-Aug-12 rlw ----	Created.
 *  04-Sep-12 rlw ----	Do a better job of coercing values to the field types.
 *  04-Sep-12 rlw ----	Allow single values to pass as 1-length arrays.
 *  05-Sep-12 rlw ----	Add double value and enum support.
 *  26-Sep-13 rlw ----	Add EnumSet support (for ExtendOptions at least).
 *  28-Oct-13 rlw ----	Add "long" support to "createAndSetValues"; add support
 *			for setting int and long values via hex strings.
 *  07-May-14 rlw ----	Add a convenience method to get stack elements (in order
 *			to pinpoint the callers of functions for identification).
 *  08-Sep-14 rlw ----	Add methods to initialize class loader strategy and to get
 *			a suitable class loader for use.  For now this uses TCCL
 *			but could be changed if need be.  This gives us a single
 *			place to implement a different strategy if needed.
 *  30-Sep-14 rlw ----	Add utility methods to convert objects and longs to byte arrays
 *			(using serialization).
 *  07-Jan-16 rlw ----	Fix Javadoc warnings found by Java 8.
 *  17-Feb-16 rlw ----	Add a new method to log the stack trace of the method's caller.
 *  18-Mar-16 rlw ----	Two new utility methods to throw an IllegalStateException if the input
 *			value is true or set (meaning not the default value).  Used for the data
 *			transfer functions of the various utility options classes.
 *			Use a different method to match option keys to field names so that we can
 *			do a case-insensitive match.
 *  06-Mar-17 rlw ----	Always return some kind of string from "getCallingMethod" ("<unknown caller>"
 *			if not known).
 *  18-Apr-18 rlw ----	Add method to compare objects with null checking.
 *  10-Mar-20 rlw ----	Prepare for GitHub.
 *  14-Apr-20 rlw ----	Rework code to avoid deprecated "Class.newInstance" method.
 *  15-Apr-20 rlw ----	New method to turn a class into a resource path.
 *  21-Dec-20 rlw ----	Update obsolete Javadoc constructs.
 *  27-Jan-21 rlw ----	New method to get a directory name from a class (package).
 *  29-Jan-21 rlw ----	Use new Intl Exception variants for convenience.
 *  07-Jul-21 rlw ----	Make the class final and the constructor private.
 *  17-Nov-21 rlw ----	Add "defaultToString". Make all parameters final.
 *  18-Dec-21 rlw #148	Method to construct map from Scriptable fields. Cleanup.
 *  24-Jan-22 rlw #79	New method to convert an object to a byte array.
 *  02-Feb-22 rlw #115	In "getMapFromObject" for the general case put the String value,
 *			not the object itself.
 *		  #115	Add methods into the Scriptable processing in "getMapFromObject".
 *  05-Feb-22 rlw #233	Add "getField" method to support the "system value" idea in Calc.
 *			And remove "getMapFromObject" which is not being used now.
 *  16-Feb-22 rlw ----	Add two flavors of "getResourceAsString" to load text from the .jar file.
 *  12-Apr-22 rlw #269	Method to parse full module/class.name into parts as well as class
 *			to parse and hold the information.
 *  14-Apr-22 rlw #273	Move math-related classes to "math" package.
 *  09-Jul-22 rlw #393	Cleanup imports.
 *  24-Aug-22 rlw ----	Handle null input to "defaultToString()".
 *  25-Aug-22 rlw ----	Another tweak to "defaultToString()" for null input.
 *  29-Aug-22 rlw #453	Add back "getMapFromObject" method.
 *  12-Oct-22 rlw #513	Move Logging to a new package.
 *  09-Apr-23 rlw #601	New method to determine if an object is an integer object.
 *  03-Jan-24 rlw #640	Method to check null and throw IllegalStateException.
 *  05-Feb-24 rlw #645	"fullToString" method for debugging purposes.
 *  26-Mar-25 rlw ----	Move "isInteger" into MathUtil.
 *  12-Oct-25 rlw #146	Add "createAndSetValues" from a Map; handle "char" fields there.
 *  16-Dec-26 rlw #145	Handle "with" methods, and use @Scriptable to find accessible fields or methods.
 */
package info.rlwhitcomb.util;

import info.rlwhitcomb.annotations.*;
import info.rlwhitcomb.logging.Logging;
import info.rlwhitcomb.math.NumericUtil;

import java.io.*;
import java.lang.reflect.*;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static info.rlwhitcomb.util.Constants.*;


/**
 * A collection of static methods mostly to deal with issues around Java classes (but actually
 * just things having to do with Java reflection).
 */
public final class ClassUtil
{
	/** A string to describe the situation where caller information is not available. */
	public static final String UNKNOWN_CALLER = "<unknown caller>";


	/**
	 * Object to contain module and class names.
	 */
	public final static class ModuleClass
	{
		/** A pattern string to parse module / class names into parts. */
		private static final String PATH_SPLIT = "\\.";


		/**
		 * The parts of the module name, such as {@code "jdk", "jcmd"}, or an empty
		 * array if a module name is not given.
		 */
		public String[] moduleParts;
		/**
		 * The parts of the class name within the module, with the last
		 * element of the array being the simple name of the class, such as:
		 * {@code "sun", "tools", "jps", "Jps"}.
		 */
		public String[] classParts;


		/**
		 * Construct and fill with empty values.
		 */
		public ModuleClass() {
		    moduleParts = new String[0];
		    classParts = new String[0];
		}

		/**
		 * Construct and parse from an input string.
		 *
		 * @param input The input module / class name.
		 */
		public ModuleClass(final String input) {
		    String[] parts = input.split("/");

		    if (parts.length == 2) {
			moduleParts = parts[0].split(PATH_SPLIT);
			classParts = parts[1].split(PATH_SPLIT);
		    }
		    else {
			classParts = parts[0].split(PATH_SPLIT);
		    }
		}

		/**
		 * Get the class simple name (last part of the class name).
		 *
		 * @return The simple name of the class.
		 */
		public String getSimpleClassName() {
		    return classParts[classParts.length - 1];
		}

		/**
		 * Reconstruct the input string from the parsed parts.
		 *
		 * @return {@code module/class}.
		 */
		@Override
		public String toString() {
		    if (moduleParts.length == 0) {
			return String.join(".", classParts);
		    }
		    else {
			return String.join("/", String.join(".", moduleParts), String.join(".", classParts));
		    }
		}
	}


	/**
	 * Private constructor since this is a utility class.
	 */
	private ClassUtil() {
	}


	private static Object findAccessMethod(final List<ScriptableObject> scriptables, final String name, final Access access) {
	    for (ScriptableObject scriptable : scriptables) {
		if (scriptable.name.equalsIgnoreCase(name) && scriptable.access.hasProper(access))
		    return scriptable.fieldOrMethod;
	    }
	    return null;
	}

	private static Method findMethod(final Method[] methods, final String methodName)
		throws NoSuchMethodException
	{
	    for (Method method : methods) {
		if (method.getName().equalsIgnoreCase(methodName))
		    return method;
	    }
	    throw new NoSuchMethodException(methodName);
	}

	/**
	 * Convert the given object to a suitable value for the given field class (which will be a real
	 * field type or a parameter type for a method.
	 *
	 * @param fieldClass  The class we need to become compatible with.
	 * @param genericType If this class is a generic type, the underlying generic type.
	 * @param value       A value to assign to that field/parameter class.
	 * @return            The input value converted to a suitable type.
	 */
	private static Object convert(final Class<?> fieldClass, final Type genericType, final Object value)
		throws NoSuchMethodException, IllegalAccessException, InvocationTargetException, ClassNotFoundException
	{
	    Class<?> valueClass = value == null ? null : value.getClass();

	    if (fieldClass == String.class) {
		return value == null ? null : value.toString();
	    }
	    else if (fieldClass == char.class) {
		char ch;

		if (value instanceof Character)
		    return (Character) value;
		else if (value instanceof CharSequence)
		    ch = ((CharSequence) value).charAt(0);
		else
		    ch = value.toString().charAt(0);

		return Character.valueOf(ch);
	    }
	    else if (fieldClass == boolean.class) {
		if (value instanceof Boolean)
		    return (Boolean) value;
		else if (value instanceof Number)
		    return ((Number) value).intValue() != 0;
		else if (value instanceof String)
		    return Boolean.valueOf((String) value);
		else
		    return value;
	    }
	    else if (fieldClass == int.class) {
		if (value instanceof Number)
		    return ((Number) value).intValue();
		else if (value instanceof String)
		    try {
			return Integer.valueOf((String) value);
		    }
		    catch (NumberFormatException nfe) {
			return Integer.valueOf((String) value, 16);
		    }
		else
		    return value;
	    }
	    else if (fieldClass == long.class) {
		if (value instanceof Number)
		    return ((Number) value).longValue();
		else if (value instanceof String)
		    try {
			return Long.valueOf((String) value);
		    }
		    catch (NumberFormatException nfe) {
			return Long.valueOf((String) value, 16);
		    }
		else
		    return value;
	    }
	    else if (fieldClass == double.class) {
		if (value instanceof Number)
		    return ((Number) value).doubleValue();
		else if (value instanceof String)
		    return Double.valueOf((String) value);
		else
		    return value;
	    }
	    else if (fieldClass.isEnum()) {
		if (value instanceof String) {
		    Method valueMethod = fieldClass.getDeclaredMethod("valueOf", String.class);
		    return valueMethod.invoke(null, ((String) value).toUpperCase());
		}
		else
		    return value;
	    }
	    else if (fieldClass.isArray()) {
		if (valueClass.isArray())
		    return value;
		else {
		    // Allow single values of the right type to pass as
		    // 1-length arrays
		    Class<?> elementType = fieldClass.getComponentType();
		    if (elementType == String.class) {
			String[] array = new String[1];
			array[0] = value == null ? null : value.toString();
			return array;
		    }
		    // TODO: more types here (we don't need them yet)?
		}
	    }
	    else if (fieldClass.isAssignableFrom(EnumSet.class)) {
		Class<?> enumClass = Class.forName(genericType.getTypeName()); // ??? WTH ???
		// Create a list of all the enum values specified by invoking the 'valueOf'
		// method on each string
		List<Object> newList = new ArrayList<Object>();
		Method valueMethod = enumClass.getDeclaredMethod("valueOf", String.class);
		if (valueClass.isArray()) {
		    Class<?> elementType = valueClass.getComponentType();
		    if (elementType == String.class) {
			int len = Array.getLength(value);
			for (int j = 0; j < len; j++) {
			    Object enumValue =
				valueMethod.invoke(null, ((String) (Array.get(value, j))).toUpperCase());
			    newList.add(enumValue);
			}
		    }
		    // else what to do??
		}
		else if (valueClass == String.class) {
		    // string value should be [a, b, c]
		    String[] setValues = CharUtil.getArrayFromSetString((String) value);
		    for (String oneValue : setValues) {
			Object enumValue = valueMethod.invoke(null, oneValue.toUpperCase());
			newList.add(enumValue);
		    }
		}
		// Now create the new set by first invoking the "noneOf" method to create
		// an empty set, then adding all the list values from above using the
		// "addAll(Collection)" method
		EnumSet<? extends Enum<?>> currentSet = null;
		Method[] fieldMethods = fieldClass.getMethods();
		Method method = findMethod(fieldMethods, "noneOf");
		currentSet = (EnumSet<? extends Enum<?>>) method.invoke(null, enumClass);
		method = findMethod(fieldMethods, "addAll");
		method.invoke(currentSet, newList);
		return currentSet;
	    }
	    return value;
	}

	/**
	 * Construct a given object (from its class) and set the key,value
	 * pairs from the input map into the object.
	 * <p> Throws a whole host of possible exceptions if the values
	 * don't have the right type as the fields.
	 *
	 * @param	clazz	The object class we want to construct.
	 * @param	map	Input map of key/value pairs to set the object properties.
	 * @return		The constructed object with all the given
	 *			properties set to their values.
	 * @throws	Throwable for whatever might go wrong.
	 */
	public static <T> T createAndSetValues(final Class<T> clazz, final Map<String, Object> map)
		throws Throwable
	{
	    List<String> keys = new ArrayList<>(map.size());
	    List<Object> values = new ArrayList<>(map.size());

	    for (Map.Entry<String, Object> entry : map.entrySet()) {
		keys.add(entry.getKey());
		values.add(entry.getValue());
	    }

	    return createAndSetValues(clazz, keys, values);
	}


	/**
	 * Construct a given object (from its class) and set the key,value
	 * pairs into the object.
	 * <p> Throws a whole host of possible exceptions if the values
	 * don't have the right type as the fields.
	 *
	 * @param	clazz	The object class we want to construct.
	 * @param	keys	The list of property names we are going to set.
	 * @param	values	The object values to set these properties to.
	 * @return		The constructed object with all the given
	 *			properties set to their values.
	 * @throws	Throwable for whatever might go wrong.
	 */
	public static <T> T createAndSetValues(final Class<T> clazz, final List<String> keys, final List<Object> values)
		throws Throwable
	{
	    T obj = null;
	    String key = "";

	    try {
		Constructor<T> constructor = clazz.getConstructor();
		obj = constructor.newInstance();
		if (obj != null) {
		    List<ScriptableObject> scriptables = getScriptables(clazz, Access.WRITABLE);

		    for (int i = 0; i < keys.size(); i++) {
			key = keys.get(i);
			Object value = values.get(i);

			Object fieldOrMethod = findAccessMethod(scriptables, key, Access.WRITABLE);

			if (fieldOrMethod instanceof Field) {
			    Field field = (Field) fieldOrMethod;
			    Class<?> fieldClass = field.getType();
			    field.setAccessible(true);

			    Object compatibleValue = convert(fieldClass, field.getGenericType(), value);
			    field.set(obj, compatibleValue);
			}
			else if (fieldOrMethod instanceof Method) {
			    Method method = (Method) fieldOrMethod;
			    Class<?>[] parameterTypes = method.getParameterTypes();
			    Type[] genericParameterTypes = method.getGenericParameterTypes();
			    Type genericType = genericParameterTypes.length > 0 ? genericParameterTypes[0] : null;
			    Object compatibleValue = convert(parameterTypes[0], genericType, value);
			    method.invoke(obj, compatibleValue);
			}
		    }
		}
	    }
	    catch (NoSuchMethodException | InstantiationException | IllegalAccessException ex) {
		throw new Intl.IllegalStateException("util#class.fieldCannotSet", key);
	    }
	    catch (InvocationTargetException ite) {
		throw ite.getTargetException();
	    }

	    return obj;
	}


	/**
	 * Extract a "field name" given a suitable method name (that is, starting
	 * with "get", "set", "with", or "is", or the name is "exists").
	 * @param methodName The actual name of the method, extracted from the class.
	 * @param access     What type of access we are looking for.
	 * @return           {@code null} if the method is not a suitable "field" getter
	 *                   or setter method, or the extracted field name (without
	 *                   the prefix) if it matches.
	 */
	private static String getFieldFromMethodName(final String methodName, final Access access) {
	    String fieldName = null;

	    // Look for the write/set methods
	    if (access == Access.WRITABLE) {
		if (methodName.startsWith("set"))
		    fieldName = methodName.substring(3);
		else if (methodName.startsWith("with"))
		    fieldName = methodName.substring(4);
	    }

	    // Else, look for read/access value methods
	    else {
		if (methodName.startsWith("get"))
		    fieldName = methodName.substring(3);
		else if (methodName.startsWith("is"))
		    fieldName = methodName.substring(2);
		else if (methodName.equals("exists"))
		    fieldName = methodName;
	    }

	    return fieldName != null ? fieldName.substring(0, 1).toLowerCase() + fieldName.substring(1) : null;
	}

	/**
	 * Tuple object to sort {@link Scriptable} fields and methods by their declared order.
	 */
	private static class ScriptableObject implements Comparable<ScriptableObject>
	{
		/** {@code -1} if there is no defined order for this field, otherwise {@code 0} or more. */
		int order;
		/** The field name (extracted from a method name). */
		String name;
		/** Whether the field is readable, etc. (always {@link Access#MUTABLE} for regular fields. */
		Access access;
		/** Either the {@link Field} or {@link Method} to actually access the data. */
		Object fieldOrMethod;

		ScriptableObject(int ord, String nm, Access acc, Object fOrM) {
		    order = ord;
		    name = nm;
		    access = acc;
		    fieldOrMethod = fOrM;
		}

		/**
		 * Sort first by {@link #order} if both have it set, otherwise
		 * alphabetically by {@link #name}, and finally by the {@link #access}
		 * (read &lt; write &lt; mutable) if the names are the same.
		 *
		 * @param o The other object to compare to.
		 * @return  {@code -1} if "this" is less than "other", {@code 0} if they are equal,
		 *          and {@code +1} if "other" is greater.
		 */
		@Override
		public int compareTo(ScriptableObject o) {
		    // Compare by order only if it is set for both objects
		    if (order >= 0 && o.order >= 0)
			return Integer.signum(order - o.order);

		    // If order not set on both, or they are the same, sort by name
		    int ret = name.compareTo(o.name);
		    if (ret != 0)
			return ret;

		    // Finally, if the names are the same, sort so read access comes first
		    return Integer.signum(access.ordinal() - o.access.ordinal());
		}
	}


	/**
	 * Find all the {@link Scriptable} fields (which includes actual fields as well as properties available via
	 * getter and setter methods) for the given class, according to the desired access.
	 *
	 * @param cls           Class for the desired objects to search.
	 * @param desiredAccess Whether to search for read methods or write methods.
	 * @return              The sorted list of actual fields as well as properties available via getter/setter methods.
	 */
	public static List<ScriptableObject> getScriptables(final Class<?> cls, final Access desiredAccess) {
	    Field[] fields = cls.getDeclaredFields();
	    Method[] methods = cls.getDeclaredMethods();
	    Scriptable annotation;
	    int order;
	    Access annotatedAccess;
	    String key;

	    List<ScriptableObject> objs = new ArrayList<>();

	    for (Field f : fields) {
		annotation = f.getAnnotation(Scriptable.class);
		if (annotation != null) {
		    order = annotation.order();
		    key = f.getName();
		    annotatedAccess = annotation.access();

		    if (annotatedAccess.hasProper(desiredAccess)) {
			objs.add(new ScriptableObject(order, key, annotatedAccess, f));
		    }
		}
	    }

	    for (Method m : methods) {
		annotation = m.getAnnotation(Scriptable.class);
		if (annotation != null) {
		    key = getFieldFromMethodName(m.getName(), desiredAccess);
		    if (key == null)
			continue;

		    order = annotation.order();
		    // Note: here the actual access *could* be set in the annotation
		    // but probably not since the method name implies it
		    objs.add(new ScriptableObject(order, key, desiredAccess, m));
		}
	    }

	    // Once all the fields are found, sort them appropriately before returning
	    Collections.sort(objs);

	    return objs;
	}

	/**
	 * Traverse the given object, finding the {@link Scriptable} elements, creating a map
	 * of the name/value pairs.
	 *
	 * @param	obj	The input object to be mapped.
	 * @return	A map of the scriptable fields and their values.
	 */
	public static Map<String, Object> getMapFromObject(final Object obj) {
	    Map<String, Object> map = new LinkedHashMap<>();
	    Class<?> cls = obj.getClass();

	    List<ScriptableObject> objs = getScriptables(cls, Access.READABLE);

	    for (ScriptableObject so : objs) {
		String key = so.name;

		if (so.fieldOrMethod instanceof Field) {
		    Field f = (Field) so.fieldOrMethod;
		    cls = f.getType();

		    try {
			f.setAccessible(true);
			if (cls == Long.class || cls == Long.TYPE) {
			    map.put(key, f.getLong(obj));
			}
			else if (cls == Integer.class || cls == Integer.TYPE) {
			    map.put(key, f.getInt(obj));
			}
			else if (cls == Short.class || cls == Short.TYPE) {
			    map.put(key, f.getShort(obj));
			}
			else if (cls == Byte.class || cls == Byte.TYPE) {
			    map.put(key, f.getByte(obj));
			}
			else if (cls == Character.class || cls == Character.TYPE) {
			    map.put(key, f.getChar(obj));
			}
			else if (cls == Boolean.class || cls == Boolean.TYPE) {
			    map.put(key, f.getBoolean(obj));
			}
			else {
			    map.put(key, f.get(obj));
			}
		    }
		    catch (IllegalAccessException ex) {
			map.put(key, null);
		    }
		}
		else {
		    Method m = (Method) so.fieldOrMethod;

		    try {
			Object value = m.invoke(obj);
			map.put(key, value);
		    }
		    catch (IllegalAccessException | InvocationTargetException ex) {
			map.put(key, null);
		    }
		}
	    }

	    return map;
	}


	/**
	 * Do the nasty bits, including trapping exceptions that would never happen,
	 * around getting a field descriptor given the object it lives in.
	 * <p> The returned field is guaranteed to be accessible when used.
	 *
	 * @param obj	The object containing the field.
	 * @param name	Name of the field to query.
	 * @return	A field descriptor for it, or {@code null} if it wasn't found
	 *		or some other error occurred (security violation).
	 */
	public static Field getField(final Object obj, final String name) {
	    try {
		Class<?> cls = obj.getClass();
		Field f = cls.getDeclaredField(name);
		f.setAccessible(true);
		return f;
	    }
	    catch (NoSuchFieldException | SecurityException ex) {
		return null;
	    }
	}


	/**
	 * Return the stack element of the given level above us.
	 * Used to identify the calling method of the caller of this method.
	 * @param	level	0 = the caller of this method, 1 = its caller
	 * @return	The {@link #UNKNOWN_CALLER} string if the level is
	 *		out of range or a formatted string that describes the
	 *		caller at the given level.
	 */
	public static String getCallingMethod(final int level) {
	    StackTraceElement[] elements = Thread.currentThread().getStackTrace();
	    if (elements == null || level + 2 >= elements.length)
		return UNKNOWN_CALLER;
	    return elements[level + 2].toString();
	}


	/**
	 * Log the stack trace of the caller of this method, using the {@link Logging#DEBUG}
	 * level.
	 * @param	logger	The logging instance to use for displaying the stack trace.
	 * @param	methodName	Optional identification of the method that is calling us,
	 *				which if supplied starts logging the call stack up one
	 *				further level (3 instead of 2).
	 */
	public static void logCallers(final Logging logger, final String methodName) {
	    StackTraceElement[] elements = Thread.currentThread().getStackTrace();
	    int startLevel = CharUtil.isNullOrEmpty(methodName) ? 2 : 3;
	    if (elements == null || elements.length < startLevel)
		return;
	    logger.debug(startLevel == 2 ? "Stack Trace:" : "Callers of " + methodName + ":");
	    for (int level = startLevel; level < elements.length; level++) {
		logger.debug("\t%1$s", elements[level].toString());
	    }
	}


	/**
	 * Initialize the class-loading strategy.
	 */
	public static void initClassLoaderStrategy() {
	}


	/**
	 * @return An appropriate {@link ClassLoader} to use (currently
	 *	the TCCL).
	 */
	public static ClassLoader getClassLoader() {
	    return Thread.currentThread().getContextClassLoader();
	}


	/**
	 * Convert a serializable object to a byte array.
	 *
	 * @param object	Any object that implements the {@link Serializable} interface.
	 * @return		The serialized bytes of that object, or {@code null} if there
	 *			was a problem (such as, the object isn't serializable).
	 */
	public static byte[] toByteArray(final Object object) {
	    try (ByteArrayOutputStream bos = new ByteArrayOutputStream();
		 ObjectOutputStream oos = new ObjectOutputStream(bos))
	    {
		oos.writeObject(object);
		return bos.toByteArray();
	    }
	    catch (IOException ioe) {
		return null;
	    }
	}


	/**
	 * Convert a long value to a byte array, according to the contract of
	 * {@link DataOutputStream#writeLong}.
	 *
	 * @param value	The value to convert.
	 * @return	The bytes of the value (but could be {@code null}
	 *		if something weird happened).
	 */
	public static byte[] toByteArray(final long value) {
	    try (ByteArrayOutputStream bos = new ByteArrayOutputStream();
		 DataOutputStream os = new DataOutputStream(bos))
	    {
		os.writeLong(value);
		return bos.toByteArray();
	    }
	    catch (IOException ioe) {
		return null;
	    }
	}


	/**
	 * Check the given option value and throw an exception with
	 * the given message if the value is {@code true} (meaning
	 * not the default value).
	 *
	 * @param value	The option value to test.
	 * @param field	The field name to put into the exception message.
	 * @throws IllegalStateException if the option value is {@code true},
	 * otherwise just return.
	 */
	public static void checkOptionTrue(final boolean value, final String field) {
	    if (value) {
		throw new Intl.IllegalStateException("util#class.optionFieldSet", field);
	    }
	}


	/**
	 * Check the given option value and throw an exception with
	 * the given message if the value is not {@code null} (meaning
	 * not the default value), or if it is a {@code String} and is
	 * non-empty.
	 *
	 * @param value	The option value to test.
	 * @param field	The field name to put into the exception message.
	 * @throws IllegalStateException if the option value is not {@code null},
	 * or non empty if the value is a {@code String}.
	 */
	public static void checkOptionSet(final Object value, final String field) {
	    if (value != null || (value instanceof String && !((String) value).isEmpty())) {
		throw new Intl.IllegalStateException("util#class.optionFieldSet", field);
	    }
	}


	/**
	 * Check that the given objects are either both null or if they meet the <code>equals()</code>
	 * criteria.
	 *
	 * @param o1	The first object (or null).
	 * @param o2	The second object (or null).
	 * @return	If both are null or both non-null and "equal" then true, else false.
	 */
	public static boolean objectsEqual(final Object o1, final Object o2) {
	    if (o1 != null && o2 != null) {
		return o1.equals(o2);
	    }
	    else if (o1 == null && o2 == null) {
		return true;
	    }
	    return false;
	}


	/**
	 * Get the package name of the given object's class and turn it into
	 * a resource path (for the TCCL).
	 *
	 * @param obj	The object whose class is to be used as a reference for resources.
	 * @return	The package name with "." changed to "/", and with leading and
	 *		trailing "/" (suitable for adding specific resource names).
	 */
	public static String getResourcePath(final Object obj) {
	    if (obj == null)
		throw new Intl.IllegalArgumentException("util#class.nullObject");
	    String path = getClassDirectory(obj.getClass());
	    return String.format("/%1$s/", path);
	}


	/**
	 * Get a relative directory name given a class, which is in a package.
	 *
	 * @param cls	The class we're dealing with.
	 * @return	The class' package expressed as a directory entry ("/" separators).
	 */
	public static String getClassDirectory(final Class<?> cls) {
	    Package pkg = cls.getPackage();
	    return pkg.getName().replace('.', '/');
	}


	/**
	 * Get the default value of {@link Object#toString} for the given object.
	 *
	 * @param obj	The object in question, which can be {@code null}.
	 * @return	What {@link Object#toString} would return if there were no intervening
	 *		superclass implementations of the <code>toString()</code> method, or
	 *		"null@0" for a null input.
	 */
	public static String defaultToString(final Object obj) {
	    return String.format("%1$s@%2$s",
		obj == null ? "null" : obj.getClass().getSimpleName(),
		Integer.toHexString(System.identityHashCode(obj)));
	}


	/**
	 * Get a "full" string value of the object: namely its "toString" value plus its
	 * simple class name.
	 *
	 * @param obj	The object in question, which can be {@code null}.
	 * @return	A "full" name for the object, which is {@code toString[class]}.
	 */
	public static String fullToString(final Object obj) {
	    return String.format("%1$s[%2$s]",
		obj == null ? "null" : obj.toString(),
		obj == null ? "NULL" : obj.getClass().getSimpleName());
	}


	/**
	 * Get the bytes of the given object.
	 *
	 * @param obj Any arbitrary object.
	 * @return    The bytes of the object's value, as best we can determine.
	 */
	public static byte[] getBytes(final Object obj) {
	    ByteArrayOutputStream baos = new ByteArrayOutputStream();	// default size
	    try {
		DataOutputStream dos = new DataOutputStream(baos);
		NumericUtil.writeRawBinaryValue(obj, dos, Charset.defaultCharset(),
			NumericUtil.ByteOrder.LSB, NumericUtil.StringLength.EOS, 0);
	    }
	    catch (IOException ioe) {
		;
	    }
	    // will be empty in case of I/O error
	    return baos.toByteArray();
	}


	/**
	 * Load a resource from this classloader and convert to a String (UTF-8 charset).
	 *
	 * @param resourcePath Should be an absolute path (beginning with "/") of the resource
	 *                     within our .jar file or CLASSPATH.
	 * @return The contents of the resource converting the bytes to a String using the UTF-8 charset.
	 */
	public static String getResourceAsString(final String resourcePath) {
	    return getResourceAsString(resourcePath, UTF_8_CHARSET);
	}


	/**
	 * Load a resource from this classloader and convert to a String using the given charset.
	 *
	 * @param resourcePath Should be an absolute path (beginning with "/") of the resource
	 *                     within our .jar file or CLASSPATH.
	 * @param charset      The character set to use to convert the bytes to a String.
	 * @return The contents of the resource converting the bytes to a String using the given charset.
	 */
	public static String getResourceAsString(final String resourcePath, final Charset charset) {
	    StringBuilder builder = new StringBuilder(CHAR_BUFFER_SIZE);
	    char[] chars = new char[CHAR_BUFFER_SIZE];

	    try (InputStreamReader isr = new InputStreamReader(ClassUtil.class.getResourceAsStream(resourcePath), charset)) {
		int read = -1;
		while ((read = isr.read(chars)) > 0) {
		    builder.append(chars, 0, read);
		}
	    }
	    catch (IOException ioe) {
		// Ignore for now
	    }

	    return builder.toString();
	}


	/**
	 * Parse a module / class name into parts.
	 *
	 * @param input The module / class name string.
	 * @return The parts of the input string, separated.
	 */
	public static ModuleClass parseModuleClassName(final String input) {
	    return new ModuleClass(input);
	}


	/**
	 * Throw an {@link IllegalStateException} if the given input value is {@code null}.
	 *
	 * @param obj    The value to check, which should be non-null.
	 * @param msgKey An {@link Intl} message key, as required by {@link Intl#getString}..
	 * @throws       IllegalStateException if the value IS null.
	 */
	public static void throwNullException(final Object obj, final String msgKey) {
	    if (obj == null) {
		throw new Intl.IllegalStateException(msgKey);
	    }
	}

}
