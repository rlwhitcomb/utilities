/*
 * The MIT License (MIT)
 *
 * Copyright (c) 2021-2026 Roger L. Whitcomb.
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
 *	Class implementing rational fractions, including many arithmetic functions.
 *
 * History:
 *  29-Jan-21 rlw ----	Initial coding, not complete.
 *  29-Jan-21 rlw ----	Continued coding and documenting.
 *  29-Jan-21 rlw ----	Add a constructor from two integer strings.
 *  30-Jan-21 rlw ----	Add "compareTo" and "hashCode" methods; implement Comparable and
 *			Serializable. Add methods to construct from strings. Add
 *			BigDecimal constructor. Add ZERO and ONE constants.
 *  30-Jan-21 rlw ----	Normalize to keep sign always in the numerator. Add "abs",
 *			"signum", and "equals"  methods.
 *  31-Jan-21 rlw ----	More methods dealing with whole number operands.
 *			Divide by long was also missing.
 *  01-Feb-21 rlw ----	Tweaks to "normalize".
 *  01-Feb-21 rlw ----	Make this a subclass of Number; implement the required methods.
 *  02-Feb-21 rlw ----	Implement GCD and LCM.
 *			Add "isWholeNumber", and "toInteger". Rework "longValue()" and
 *			"intValue()" in terms of "toInteger" now. Add "intValueExact()"
 *			and "longValueExact()" as well. Add "increment()" and "decrement()",
 *			as well as two more constant values.
 *  03-Feb-21 rlw ----	General cleanup.
 *			Tweak the two patterns and their doc.
 *			More tweaking.
 *  09-Mar-21 rlw ----	The two and three string patterns are still not right...
 *  26-Mar-21 rlw ----	Move some methods from NumericUtil to MathUtil.
 *  29-Mar-21 rlw ----	Add a flag to signal this fraction should always be represented
 *			as a proper fraction (helps with @F formatting in Calc).
 *  27-Jul-21 rlw ----	Add "pow" function.
 *  27-Jul-21 rlw ----	Negative powers and special cases for 0 and 1. Add "reciprocal".
 *  28-Jul-21 rlw ----	Beef up the "valueOf" with treatment of the Unicode fraction chars.
 *  06-Aug-21 rlw ----	And ... finish that work.
 *  25-Aug-21 rlw ----	Correct a typo in the INT_FRAC regex.
 *			Display the input value in the "unsupportedFormat" exception.
 *  05-Oct-21 rlw ----	Strip trailing zeros in "toDecimal".
 *  02-Dec-21 rlw #124	Tweak default display, not proper form.
 *  14-Jan-22 rlw ----	Some optimizations in "pow()".
 *  10-Feb-22 rlw ----	Oops! Modulus is non-integer part after division (as in @F formatting).
 *  23-Mar-22 rlw ----	Allow '+' in "fractionValue" and other input patterns also.
 *  14-Apr-22 rlw #273	Move to "math" package.
 *  08-Jul-22 rlw #393	Cleanup imports.
 *  15-Sep-22 rlw #485	Make the "remainder" function public.
 *		  #485	Add "floor" and "ceil" functions.
 *  27-Sep-22 rlw #494	Fix code scanning issue with the special fraction characters.
 *  12-Oct-22 rlw #514	Update text resource package.
 *  20-Oct-22 rlw ----	Add "valueOf(Number)" method.
 *  26-Nov-22 rlw #559	Add "isZero" and "precision" for help with complex rational calculations.
 *			Some other optimizations.
 *  17-Dec-22 rlw #559	New "valueOf(Object)" method.
 *  20-Dec-22 rlw #559	Address negative scale errors in BigDecimal constructor.
 *			Numerous tweaks, including new "properFraction" static method.
 *  31-Dec-22 rlw #558	New methods for Quaternions.
 *  05-Jan-23 rlw #558	Make "properFraction" into a method for Object; new copy constructor.
 *  20-Feb-23 rlw #244	Implement formatting with thousands separators.
 *  09-May-23 rlw ----	Move F_ZERO into here (too weird inside ComplexNumber).
 *  30-Jan-24 rlw #649	Add parameter to "internalToString" for adding spaces or not (soon to be extended).
 *			Move the "space" parameter up to callers.
 *  16-May-24 rlw ----	Add "part" and "setPart" methods to access numerator and denominator separately;
 *			new "getInteger" helper method.
 *  30-Jan-25 rlw #702	New "idivide" and "toNearestInteger" methods; so we can rework "remainder" methods.
 *  07-Mar-25 rlw #710	New constructor with integer values.
 *  13-Apr-25 rlw #702	Fix "remainder".
 *  28-Jun-25 rlw #695	New "toIntExact()" method.
 *  22-Jul-25 rlw #677	"divideAndRemainder" and "toIntegerFraction" methods.
 *  10-Dec-25 rlw #643	More continued fraction support.
 *  23-Jan-26 rlw #803	"mediant" method.
 *  14-Aug-26 rlw #841	"sqrt" method; cleanup exception construction.
 */
package info.rlwhitcomb.math;

import info.rlwhitcomb.math.Num;
import static info.rlwhitcomb.util.Constants.*;
import info.rlwhitcomb.util.Intl;

import java.io.Serializable;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.util.Arrays;
import java.util.regex.Matcher;
import java.util.regex.Pattern;


/**
 * A class used to implement a rational number system, keeping exact accuracy in
 * {@link BigInteger} numerator and denominator.
 * <p> Fractions are maintained in least common denominator form, with the sign
 * of the fraction kept in the numerator only.
 */
public class BigFraction extends Number
	implements Comparable<BigFraction>, Serializable
{
	private static final long serialVersionUID = 3889374235914093689L;

	/** A signed integer (subpattern of other patterns). */
	private static final String SIGNED_INT = "([+\\-]?[0-9]+)";

	/** Blank or other separator (subpattern of other patterns). */
	private static final String SEP = "(\\s+|\\s*[,/;]\\s*)";

	/** A signed fraction (special Unicode characters) (another subpattern). */
	public static final String SIGNED_FRAC_STRING = "([+\\-]?[\\xBC-\\xBE\\u2189[\\u2150-\\u215E]])";
	/** The pattern for a single (signed) fraction character. */
	private static final Pattern SIGNED_FRAC = Pattern.compile(SIGNED_FRAC_STRING);

	/** The pattern string for three ints, as in "int [&nbsp;,/;] numer [&nbsp;,/;] denom". */
	private static final String THREE_INTS_STRING = SIGNED_INT + SEP + SIGNED_INT + SEP + SIGNED_INT;
	/** The pattern for three ints, as in "int [&nbsp;,/;] numer [&nbsp;,/;] denom". */
	private static final Pattern THREE_INTS = Pattern.compile(THREE_INTS_STRING);

	/** The pattern string used for two ints, as in "numer [&nbsp;,/;] denom". */
	private static final String TWO_INTS_STRING = SIGNED_INT + SEP + SIGNED_INT;
	/** The pattern used for two ints, as in "numer [&nbsp;,/;] denom". */
	private static final Pattern TWO_INTS = Pattern.compile(TWO_INTS_STRING);

	/** The pattern string for an int and a fraction character, as in "int [&nbsp;,/;] frac". */
	private static final String INT_FRAC_STRING = SIGNED_INT + SEP + "?" + SIGNED_FRAC_STRING;
	/** The pattern for an int and a fraction character, as in "int [&nbsp;,/;] frac". */
	private static final Pattern INT_FRAC = Pattern.compile(INT_FRAC_STRING);

	/** The regular format to display. */
	private static final String REGULAR_FORMAT = "%1$s / %2$s";
	/** The "condensend" format to display (without extra spaces). */
	private static final String CONDENSED_FORMAT = "%1$s/%2$s";
	/** The "proper" format for display. */
	private static final String PROPER_FORMAT = "%1$s %2$s/%3$s";
	/** The "proper" format for display, with extra spaces. */
	private static final String PROPER_EXPANDED_FORMAT = "%1$s %2$s / %3$s";


	/** A value of {@code 0/1} (integer 0) as a fraction. */
	public static final BigFraction ZERO = new BigFraction(BigInteger.ZERO);

	/** A value of {@code 1/1} (integer 1) as a fraction. */
	public static final BigFraction ONE = new BigFraction();

	/** A value of {@code -1/1} (integer negative 1) as a fraction. */
	public static final BigFraction MINUS_ONE = new BigFraction(-1);

	/** A value of {@code 2/1} (integer 2) as a fraction. */
	public static final BigFraction TWO = new BigFraction(2);

	/** A value of {@code 1/2} (one-half) as a fraction. */
	public static final BigFraction ONE_HALF = new BigFraction(1, 2);

	/**
	 * A fraction value of zero, with "alwaysProper" set.
	 */
	public static final BigFraction F_ZERO = properFraction(0);


	/** Conversion table from Unicode fraction characters to real fractions. */
	private static final int[][] FRACTIONS = {
	    {  1,  4 },
	    {  1,  2 },
	    {  3,  4 },
	    {  1,  7 },
	    {  1,  9 },
	    {  1, 10 },
	    {  0,  3 },
	    {  1,  3 },
	    {  2,  3 },
	    {  1,  5 },
	    {  2,  5 },
	    {  3,  5 },
	    {  4,  5 },
	    {  1,  6 },
	    {  5,  6 },
	    {  1,  8 },
	    {  3,  8 },
	    {  5,  8 },
	    {  7,  8 }
	};


	/** The exact integer numerator of this fraction (could be negative). */
	private BigInteger numer;
	/** The exact integer denominator of this fraction (always positive). */
	private BigInteger denom;
	/**
	 * Flag to say this fraction is supposed to always be "proper"
	 * (affects {@link #toString} method).
	 */
	private boolean alwaysProper = false;


	/**
	 * Normalize a possibly signed value, that is, allow either {@code '+'} or {@code '-'}
	 * but return only a {@code '-'} and the remaining value if so (strip the leading {@code '+'}
	 * because other methods don't recognize it).
	 *
	 * @param input A string with leading sign character.
	 * @return      The input with any leading {@code '+'} stripped off.
	 */
	private static String normalizeSign(final String input) {
	    if (!input.isEmpty()) {
		if (input.charAt(0) == '+') {
		    return input.substring(1);
		}
	    }
	    return input;
	}

	/**
	 * Helper function to normalize the sign of a matched integer value.
	 *
	 * @param m      The matcher that matches one of our patterns.
	 * @param group The group number within the pattern.
	 * @return      The specified group, with the matched {@code '+'} stripped off
	 *              (because the {@code BigInteger} constructor won't recognize it).
	 */
	private static String groupInt(final Matcher m, final int group) {
	    return normalizeSign(m.group(group));
	}

	/**
	 * Convert a string of <code>- <i>fraction</i></code> to a real fraction value.
	 *
	 * @param value A string consisting of an optional sign and a single
	 *              Unicode fraction character (hopefully I found them all!)
	 *		(should match Calc.g4 list)
	 * @return The real fraction value.
	 * @throws IllegalArgumentException if the character/string is not recognized.
	 */
	private static BigFraction fractionValue(final String value) {
	    String frac = value;
	    boolean negative = !frac.isEmpty() && frac.charAt(0) == '-';
	    int index = 0;

	    if (negative)
		frac = value.substring(1);

	    switch (frac) {
		case "\u00BC": index = 0;  break; /* 1/4  */
		case "\u00BD": index = 1;  break; /* 1/2  */
		case "\u00BE": index = 2;  break; /* 3/4  */
		case "\u2150": index = 3;  break; /* 1/7  */
		case "\u2151": index = 4;  break; /* 1/9  */
		case "\u2152": index = 5;  break; /* 1/10 */
		case "\u2189": index = 6;  break; /* 0/3  */
		case "\u2153": index = 7;  break; /* 1/3  */
		case "\u2154": index = 8;  break; /* 2/3  */
		case "\u2155": index = 9;  break; /* 1/5  */
		case "\u2156": index = 10; break; /* 2/5  */
		case "\u2157": index = 11; break; /* 3/5  */
		case "\u2158": index = 12; break; /* 4/5  */
		case "\u2159": index = 13; break; /* 1/6  */
		case "\u215A": index = 14; break; /* 5/6  */
		case "\u215B": index = 15; break; /* 1/8  */
		case "\u215C": index = 16; break; /* 3/8  */
		case "\u215D": index = 17; break; /* 5/8  */
		case "\u215E": index = 18; break; /* 7/8  */
		default:
		    throw new Intl.IllegalArgumentException("math#fraction.unknownFracChar", frac);
	    }

	    if (negative)
		return new BigFraction(-FRACTIONS[index][0], FRACTIONS[index][1]);
	    else
		return new BigFraction(FRACTIONS[index][0], FRACTIONS[index][1]);
	}


	/**
	 * Default constructor -- a value of one.
	 */
	public BigFraction() {
	    this(1L);
	}

	/**
	 * Construct a whole number fraction ({@code n / 1}) from the given
	 * value.
	 *
	 * @param n The whole number numerator.
	 */
	public BigFraction(final long n) {
	    this(n, 1L);
	}

	/**
	 * Construct a whole number fraction ({@code n / 1}) from the given
	 * value.
	 *
	 * @param n The whole number numerator.
	 */
	public BigFraction(final BigInteger n) {
	    this(n, BigInteger.ONE);
	}

	/**
	 * Construct a fraction from the given numerator and denominator,
	 * normalized to the greatest common denominator.
	 *
	 * @param numerator	The numerator of this new fraction.
	 * @param denominator	The denominator of this new fraction.
	 */
	public BigFraction(final long numerator, final long denominator) {
	    this(BigInteger.valueOf(numerator), BigInteger.valueOf(denominator));
	}

	/**
	 * Construct a fraction from the given numerator and denominator,
	 * normalized to the greatest common denominator.
	 *
	 * @param numerator	The numerator of this new fraction.
	 * @param denominator	The denominator of this new fraction.
	 */
	public BigFraction(final int numerator, final int denominator) {
	    this(BigInteger.valueOf((long) numerator), BigInteger.valueOf((long) denominator));
	}

	/**
	 * Construct a fraction from a decimal value.
	 * <p> Done by separating the whole number and fraction parts, and making a
	 * rational fraction out of whatever decimal parts we have.
	 *
	 * @param value	A decimal value to convert.
	 */
	public BigFraction(final BigDecimal value) {
	    int pow = Math.max(value.scale(), 0);
	    BigDecimal whole = value.scaleByPowerOfTen(pow);

	    normalize(whole.toBigIntegerExact(), MathUtil.tenPower(pow));
	}

	/**
	 * Construct a fraction from the given string in one of several forms:
	 * <ul><li>one integer number - a whole number</li>
	 * <li>two integers separated by comma, semicolon, or slash</li>
	 * <li>three integers (as in {@code 3 1/2})</li>
	 * <li>or some combination with the Unicode fraction characters</li>
	 * </ul>
	 *
	 * @param value	A string formatted as above.
	 * @return	The resulting fraction value.
	 * @throws	IllegalArgumentException if the string doesn't match one
	 *		of the supported formats.
	 */
	public static BigFraction valueOf(final String value) {
	    Matcher m3 = THREE_INTS.matcher(value);
	    if (m3.matches()) {
		return new BigFraction(groupInt(m3, 1), groupInt(m3, 3), groupInt(m3, 5));
	    }
	    else {
		Matcher m2 = TWO_INTS.matcher(value);
		if (m2.matches()) {
		    return new BigFraction(groupInt(m2, 1), groupInt(m2, 3));
		}
		else {
		    Matcher m1 = INT_FRAC.matcher(value);
		    if (m1.matches()) {
			BigFraction fraction = fractionValue(groupInt(m1, 3));
			BigInteger integer   = new BigInteger(groupInt(m1, 1));
			int fracSgn = fraction.signum();
			int intSgn  = integer.signum();
			boolean negative = fracSgn < 0 || intSgn < 0;
			BigFraction fullValue = new BigFraction(integer).abs().add(fraction.abs());
			if (negative)
			    return fullValue.negate();
			else
			    return fullValue;
		    }
		    else {
			Matcher m0 = SIGNED_FRAC.matcher(value);
			if (m0.matches()) {
			    return fractionValue(normalizeSign(value));
			}
			else {
			    try {
				return new BigFraction(new BigInteger(normalizeSign(value)));
			    }
			    catch (NumberFormatException nfe) {
				;
			    }
			}
		    }
		}
	    }
	    throw new Intl.IllegalArgumentException("math#fraction.unsupportedFormat", value);
	}

	/**
	 * Construct a fraction value given another {@link Number} value.
	 *
	 * @param num	The given number to convert.
	 * @return	The equivalent fraction value.
	 */
	public static BigFraction valueOf(final Number num) {
	    if (num instanceof BigFraction) {
		return new BigFraction((BigFraction) num);
	    }
	    else if (num instanceof BigDecimal) {
		return new BigFraction((BigDecimal) num);
	    }
	    else if (num instanceof BigInteger) {
		return new BigFraction((BigInteger) num);
	    }
	    else if (num instanceof ContinuedFraction) {
		return ((ContinuedFraction) num).toFraction();
	    }
	    else if (num instanceof Double || num instanceof Float) {
		return new BigFraction(new BigDecimal(num.doubleValue(), MathContext.DECIMAL128));
	    }
	    else {
		return new BigFraction(num.longValue());
	    }
	}

	/**
	 * Construct a fraction value given an arbitrary object.
	 *
	 * @param obj	Some (compatible) object.
	 * @return	The equivalent fraction, if possible, or {@code null} if there is no conversion,
	 *		but a null input gives a fraction value of zero.
	 */
	public static BigFraction valueOf(final Object obj) {
	    if (obj == null)
		return ZERO;

	    if (obj instanceof Number)
		return valueOf((Number) obj);

	    if (obj instanceof String) {
		try {
		    return valueOf((String) obj);
		}
		catch (IllegalArgumentException iae) {
		    ;
		}
	    }

	    return null;
	}

	/**
	 * Construct a fraction given an integer value, numerator, and denominator as integer strings.
	 *
	 * @param intString	The whole number part.
	 * @param numerString	The numerator part string.
	 * @param denomString	The denominator string.
	 * @throws NumberFormatException if one of the strings is not in integer format.
	 */
	public BigFraction(final String intString, final String numerString, final String denomString) {
	   this(new BigInteger(intString), new BigInteger(numerString), new BigInteger(denomString));
	}

	/**
	 * Construct a fraction given the numerator and denominator values as integer strings.
	 *
	 * @param numerString	The numerator as an integer string.
	 * @param denomString	The denominator.
	 * @throws NumberFormatException if one of the strings is not in integer format.
	 */
	public BigFraction(final String numerString, final String denomString) {
	    this(new BigInteger(numerString), new BigInteger(denomString));
	}

	/**
	 * Construct a fraction with a whole number value, plus numerator and denominator.
	 *
	 * @param integer	The integer (whole number) part.
	 * @param numerator	The numerator of the fraction part.
	 * @param denominator	The denominator of the fraction part.
	 */
	public BigFraction(final long integer, final long numerator, final long denominator) {
	    this(BigInteger.valueOf(integer), BigInteger.valueOf(numerator), BigInteger.valueOf(denominator));
	}

	/**
	 * Construct a fraction with a whole number value, plus numerator and denominator.
	 * <p> Deal righteously with any mix of positive/negative values for the parts:
	 * <ul><li>numer,denom are normalized with the sign in the numerator</li>
	 * <li>then, if fraction or integer are either one or both negative, then the whole value is negative</li>
	 * <li>regardless of signs, the resulting value is <code>+/- int + frac</code></li>
	 * </ul>
	 *
	 * @param integer	The integer value.
	 * @param numerator	The numerator value.
	 * @param denominator	The denominator value.
	 */
	public BigFraction(final BigInteger integer, final BigInteger numerator, final BigInteger denominator) {
	    boolean negative = false;
	    BigFraction fraction = new BigFraction(numerator, denominator);
	    int wholeSgn = integer.signum();
	    int fracSgn  = fraction.signum();
	    if (wholeSgn < 0 || fracSgn < 0)
		negative = true;

	    BigFraction value = new BigFraction(integer);
	    value = value.abs().add(fraction.abs());
	    if (negative)
		this.numer = value.negate().numer;
	    else
		this.numer = value.numer;
	    this.denom = value.denom;
	}

	/**
	 * Construct a fraction from the given numerator and denominator,
	 * normalized to the greatest common denominator.
	 *
	 * @param numerator	The numerator of this new fraction.
	 * @param denominator	The denominator of the fraction.
	 * @throws ArithmeticException if the denominator equals {@link BigInteger#ZERO}.
	 */
	public BigFraction(final BigInteger numerator, final BigInteger denominator) {
	    normalize(numerator, denominator);
	}

	/**
	 * Copy an existing fraction into a new one.
	 *
	 * @param frac An existing fraction to copy.
	 */
	public BigFraction(final BigFraction frac) {
	    this(frac.numer, frac.denom);
	    if (frac.alwaysProper)
		alwaysProper = true;
	}

	/**
	 * Construct a "proper" fraction.
	 *
	 * @param value A long value to convert.
	 * @return      The equivalent fraction, marked as "always proper".
	 */
	public static BigFraction properFraction(final long value) {
	    return new BigFraction(value).setAlwaysProper(true);
	}

	/**
	 * Construct a "proper" fraction.
	 *
	 * @param value An arbitrary value to convert.
	 * @return      The equivalent fraction, marked as "always proper".
	 */
	public static BigFraction properFraction(final Object value) {
	    return BigFraction.valueOf(value).setAlwaysProper(true);
	}

	/**
	 * Normalize values and set the internal fields from the given values.
	 * <p> Divides both numerator and denominator values by their GCD before
	 * setting into the {@link #numer} and {@link #denom} fields. Normalizes
	 * zero to the canonical form, and sets the sign on the numerator (so
	 * {@link #negate} and {@link #abs} work correctly).
	 *
	 * @param num	The proposed numerator.
	 * @param den	The proposed denominator.
	 * @throws ArithmeticException if the proposed denominator is zero.
	 */
	private void normalize(final BigInteger num, final BigInteger den) {
	    // Manage the overall sign of the fraction from the signs of numerator and denominator
	    int signNum = num.signum();
	    int signDen = den.signum();

	    // For now (at least), we cannot handle infinite values (divide by zero)
	    if (signDen == 0)
		throw new Intl.ArithmeticException("math#fraction.noZeroDenominator");

	    // Normalize zero to "0/1"
	    if (signNum == 0) {
		numer = BigInteger.ZERO;
		denom = BigInteger.ONE;
	    }
	    else {
		// Reduce the fraction to its lowest common denominator
		BigInteger gcd = num.gcd(den);

		BigInteger n = num.divide(gcd);
		BigInteger d = den.divide(gcd);

		// Normalize sign to be on the numerator only
		if (signDen < 0) {
		    numer = n.negate();
		    denom = d.negate();
		}
		else {
		    numer = n;
		    denom = d;
		}
	    }
	}

	/**
	 * Is this fraction actually zero? That is, the numerator is zero.
	 * <p> This assumes our values are kept normalized.
	 * <p> This is also equivalent to a comparison with {@link #ZERO}.
	 *
	 * @return {@code true} if the numerator is zero, without regard to
	 * the denominator (although it should always be one, from the
	 * normalization process).
	 */
	public boolean isZero() {
	    return numer.equals(BigInteger.ZERO);
	}

	/**
	 * Is this fraction actually a whole number? That is,
	 * the denominator is one.
	 * <p> This does really assume that our values are kept normalized
	 * to the greatest common denominator, so that {@code 4/2} for instance
	 * would return true (because it was reduced to {@code 2/1}).
	 *
	 * @return {@code true} if the denominator is one, and this
	 * fraction actually represents a whole number.
	 */
	public boolean isWholeNumber() {
	    return denom.equals(BigInteger.ONE);
	}

	/**
	 * Get the precision of a {@link BigInteger}.
	 *
	 * @param iValue The integer value to test.
	 * @return       Number of digits of the unsigned integer value.
	 */
	private int iPrecision(final BigInteger iValue) {
	    String string = iValue.toString();
	    int length = string.length();

	    return string.charAt(0) == '-' ? length - 1 : length;
	}

	/**
	 * Get the precision of this fraction, which is the maximum of the numerator
	 * precision and the denominator precision. Precision of integers is the
	 * number of digits (not including sign).
	 *
	 * @return The precision of the fraction.
	 */
	public int precision() {
	    return Math.max(iPrecision(numer), iPrecision(denom));
	}

	/**
	 * Get a {@link BigInteger} value from the given object.
	 *
	 * @param obj Some arbitrary object, which presumably will result
	 *            in an integer value.
	 * @return    That object converted to its integer value.
	 * @throws    IllegalArgumentException if there's no possible conversion.
	 * @throws    ArithmeticException if the conversion couldn't be made exactly
	 *            (because of a fractional part).
	 */
	public static BigInteger getInteger(final Object obj) {
	    if (obj instanceof BigInteger)
		return (BigInteger) obj;

	    if (obj instanceof BigDecimal)
		return ((BigDecimal) obj).toBigIntegerExact();

	    if (obj instanceof BigFraction)
		return ((BigFraction) obj).toIntegerExact();

	    if (obj instanceof ComplexNumber)
		return ((ComplexNumber) obj).toBigIntegerExact();

	    if (obj instanceof Quaternion)
		return ((Quaternion) obj).toBigIntegerExact();

	    if (obj instanceof ContinuedFraction)
		return ((ContinuedFraction) obj).toIntegerExact();

	    if (obj instanceof Number)
		return new BigDecimal(((Number) obj).toString()).toBigIntegerExact();

	    return new BigInteger(obj.toString());
	}

	/**
	 * Access either the numerator or denominator (indexing).
	 *
	 * @param index Either 0 or 1 to access the numerator or denominator.
	 * @return      The appropriate part.
	 */
	public BigInteger part(final int index) {
	    switch (index) {
		case 0: return numer;
		case 1: return denom;
		default:
		    throw new Intl.IllegalArgumentException("math#complex.badIndex", index);
	    }
	}

	/**
	 * Set either numerator or denominator separately (returning a new value).
	 *
	 * @param index Either 0 or 1 to set the numerator or denominator respectively.
	 * @param obj   The respective value to set.
	 * @return      New fraction with the specified part changed.
	 */
	public BigFraction setPart(final int index, final Object obj) {
	    BigFraction result;
	    BigInteger value = getInteger(obj);

	    switch (index) {
		case 0:
		    result = new BigFraction(value, denom);
		    break;
		case 1:
		    result = new BigFraction(numer, value);
		    break;
		default:
		    throw new Intl.IllegalArgumentException("math#complex.badIndex", index);
	    }
	    if (alwaysProper)
		result.setAlwaysProper(true);

	    return result;
	}

	/**
	 * @return Whether or not this fraction is always formatted as a proper fraction.
	 */
	public boolean isAlwaysProper() {
	    return alwaysProper;
	}

	/**
	 * Set the flag to indicate this fraction should format (always) as
	 * a "proper" string, or not.
	 *
	 * @param proper Whether or not to always format as a proper fraction.
	 * @return       This fraction (so other operations can be chained).
	 */
	public BigFraction setAlwaysProper(final boolean proper) {
	    alwaysProper = proper;
	    return this;
	}

	/**
	 * Compute the double value of this fraction.
	 *
	 * @return The decimal equivalent to ~18 digits.
	 */
	@Override
	public double doubleValue() {
	    return toDecimal(MathContext.DECIMAL64).doubleValue();
	}

	/**
	 * Compute the float value of this fraction.
	 *
	 * @return The decimal equivalent to ~8 digits.
	 */
	@Override
	public float floatValue() {
	    return toDecimal(MathContext.DECIMAL32).floatValue();
	}

	/**
	 * Compute the long value of this fraction.
	 *
	 * @return The (possibly truncated) long equivalent of this fraction.
	 */
	@Override
	public long longValue() {
	    return toInteger().longValue();
	}

	/**
	 * Convert this fraction to an exact {@code long} value.
	 *
	 * @return The exact long value of this fraction, if possible.
	 * @throws ArithmeticException if this value is not a whole
	 * number or the value is out of range of a {@code long} type.
	 */
	public long longValueExact() {
	    if (isWholeNumber()) {
		return numer.longValueExact();
	    }
	    throw new Intl.ArithmeticException("calc#noConvertInteger", this);
	}

	/**
	 * Compute the integer value of this fraction.
	 *
	 * @return The (possibly truncated) int equivalent of this fraction.
	 */
	@Override
	public int intValue() {
	    return toInteger().intValue();
	}

	/**
	 * Convert this fraction to an exact {@code int} value.
	 *
	 * @return The exact int value of this fraction, if possible.
	 * @throws ArithmeticException if this value is not a whole
	 * number or the value is out of range of an {@code int} type.
	 */
	public int intValueExact() {
	    if (isWholeNumber()) {
		return numer.intValueExact();
	    }
	    throw new Intl.ArithmeticException("calc#noConvertInteger", this);
	}

	/**
	 * Negate this fraction.
	 *
	 * @return	The negative value of this fraction, which is the negative
	 *		of this numerator, over the same denominator.
	 */
	public BigFraction negate() {
	    if (isZero())
		return this;

	    return new BigFraction(numer.negate(), denom);
	}

	/**
	 * Increment the value by one.
	 *
	 * @return {@code (numer/denom) + 1/1}.
	 */
	public BigFraction increment() {
	    return add(ONE);
	}

	/**
	 * Decrement the value by one.
	 *
	 * @return {@code (numer/denom) - 1/1}.
	 */
	public BigFraction decrement() {
	    return subtract(ONE);
	}

	/**
	 * Add the given whole number to this fraction.
	 *
	 * @param value	The other (whole) number to add.
	 * @return	A new fraction increased by the {@code value}.
	 */
	public BigFraction add(final long value) {
	    if (value == 0L)
		return this;

	    return add(new BigFraction(value));
	}

	/**
	 * Add the other fraction to this one.
	 *
	 * @param other	The fraction to add to this one.
	 * @return	The result of the addition, over the least common denominator.
	 */
	public BigFraction add(final BigFraction other) {
	    // Adding zero to any number yields the same number
	    if (other.isZero())
		return this;

	    // On the other hand, if we are zero, then return the other
	    if (this.isZero())
		return other;

	    BigInteger num = this.numer;
	    BigInteger den = this.denom;

	    boolean sameDenom = den.equals(other.denom);

	    if (sameDenom) {
		// If the fractions have the same denominator, simply add the numerators
		num = num.add(other.numer);
	    }
	    else {
		// General algorithm: putting on a common denominator and adding the resulting numerators
		num = num.multiply(other.denom).add(other.numer.multiply(den));
	    }

	    if (num.equals(BigInteger.ZERO))
		return ZERO;

	    if (!sameDenom) {
		den = den.multiply(other.denom);
	    }

	    return new BigFraction(num, den);
	}

	/**
	 * Compute the mediant value of this fraction and the other.
	 * <p> The value would be {@code (n1 + n2) / (d1 + d2)}, which
	 * will always be between f1 and f2.
	 *
	 * @param other The second value to compute with.
	 * @return      A new fraction with the mediant value of the two.
	 */
	public BigFraction mediant(final BigFraction other) {
	    // Note: important that the sign is always normalized to the numerator
	    BigInteger num = this.numer.add(other.numer);
	    // and thus the denominator will always be positive
	    BigInteger den = this.denom.add(other.denom);

	    return new BigFraction(num, den);
	}

	/**
	 * Subtract the given whole number from this fraction.
	 *
	 * @param value	The whole number to subtract.
	 * @return	Result of the subtraction.
	 */
	public BigFraction subtract(final long value) {
	    if (value == 0L)
		return this;

	    return subtract(new BigFraction(value));
	}

	/**
	 * Subtract the other fraction from this one.
	 *
	 * @param other	The fraction to subtract from this one.
	 * @return	The result of the subtraction, over the least common denominator.
	 */
	public BigFraction subtract(final BigFraction other) {
	    // Subtracting zero from any number yields the same number
	    if (other.isZero())
		return this;

	    // Subtracting any number from zero yields the negative
	    if (this.isZero())
		return other.negate();

	    BigInteger num = this.numer;
	    BigInteger den = this.denom;

	    boolean sameDenom = den.equals(other.denom);

	    if (sameDenom) {
		// Same denominator, simply subtract the numerators
		num = num.subtract(other.numer);
	    }
	    else {
		// Otherwise, general algorithm: put over a common denominator
		num = num.multiply(other.denom).subtract(other.numer.multiply(den));
	    }

	    if (num.equals(BigInteger.ZERO))
		return ZERO;

	    if (!sameDenom) {
		den = den.multiply(other.denom);
	    }

	    return new BigFraction(num, den);
	}

	/**
	 * Multiply this fraction by the given long value, which is the result of
	 * multiplying the numerator by the given value, over the same denominator,
	 * but to the least common denominator.
	 *
	 * @param value	The other value to multiply this fraction by.
	 * @return	The result of multiplying this fraction by the given whole number.
	 */
	public BigFraction multiply(final long value) {
	    if (isZero() || value == 0L)
		return ZERO;
	    else if (value == 1L)
		return this;
	    else if (this.equals(ONE))
		return new BigFraction(value);

	    return multiply(new BigFraction(value));
	}

	/**
	 * Multiply this fraction by the given other fraction, which is the result of
	 * multiplying the numerators over the denominators multiplied together, then
	 * reduced to a common denominator.
	 *
	 * @param other	The other fraction to multiply by.
	 * @return	The result of multiplying this fraction by the other one.
	 */
	public BigFraction multiply(final BigFraction other) {
	    if (isZero() || other.isZero())
		return ZERO;
	    else if (other.equals(ONE))
		return this;
	    else if (this.equals(ONE))
		return other;

	    return new BigFraction(numer.multiply(other.numer), denom.multiply(other.denom));
	}

	/**
	 * Return a new fraction which is the result of this fraction divided by the
	 * given whole number.
	 *
	 * @param value	The whole number to divide by.
	 * @return	The result of {@code this.n / (this.d * value)}.
	 */
	public BigFraction divide(final long value) {
	    if (value == 0L)
		throw new Intl.ArithmeticException("math#fraction.divideByZero");
	    else if (value == 1L)
		return this;

	    return new BigFraction(numer, denom.multiply(BigInteger.valueOf(value)));
	}

	/**
	 * Return a new fraction which is the result of this fraction divided by the
	 * given whole number.
	 *
	 * @param value	The whole number to divide by.
	 * @return	The result of {@code this.n / (this.d * value)}.
	 */
	public BigFraction divide(final BigInteger value) {
	    if (value.equals(BigInteger.ZERO))
		throw new Intl.ArithmeticException("math#fraction.divideByZero");
	    else if (value.equals(BigInteger.ONE))
		return this;
	    else if (this.equals(ONE))
		return new BigFraction(BigInteger.ONE, value);

	    return new BigFraction(numer, denom.multiply(value));
	}

	/**
	 * Return a new fraction which is the result of this fraction divided by {@code other}.
	 *
	 * @param other	The fraction to divide by.
	 * @return	The result of {@code (this.n/this.d) / (other.n/other.d)}, which is
	 *		the same as {@code (this.n * other.d), (this.d * other.n)}.
	 */
	public BigFraction divide(final BigFraction other) {
	    if (other.isZero())
		throw new Intl.ArithmeticException("math#fraction.divideByZero");
	    else if (isZero())
		return ZERO;
	    else if (other.equals(ONE))
		return this;
	    else if (this.equals(ONE))
		return other.reciprocal();

	    // Invert other and multiply
	    return new BigFraction(numer.multiply(other.denom), denom.multiply(other.numer));
	}

	/**
	 * Return a new whole number fraction which is the result of this divided by {@code other}.
	 *
	 * @param other The fraction to divide by.
	 * @return      Only the integer part of the division result.
	 */
	public BigFraction idivide(final BigFraction other) {
	    BigFraction fullResult = divide(other);
	    return fullResult.toIntegerFraction();
	}

	/**
	 * Return a new fraction which is the remainder of this fraction divided by the
	 * given whole number.
	 *
	 * @param value	The whole number to divide by.
	 * @return	The result of {@code this.n % (this.d * value)}.
	 */
	public BigFraction remainder(final long value) {
	    return remainder(new BigFraction(value));
	}

	/**
	 * Return a new fraction which is the remainder of this fraction divided by the
	 * given whole number.
	 *
	 * @param value	The whole number to divide by.
	 * @return	The result of {@code this.n % (this.d * value)}.
	 */
	public BigFraction remainder(final BigInteger value) {
	    return remainder(new BigFraction(value));
	}

	/**
	 * Return a new fraction which is the remainder of this fraction divided by {@code other}.
	 *
	 * @param other	The fraction to divide by.
	 * @return	The result of {@code (this.n/this.d) % (other.n/other.d)}.
	 */
	public BigFraction remainder(final BigFraction other) {
	    BigFraction quotient = idivide(other);
	    return subtract(quotient.multiply(other));
	}

	/**
	 * Compute both the integer division quotient and its remainder in one operation.
	 *
	 * @param other The fraction to divide by.
	 * @return      The quotient in [0] and the remainder in [1].
	 */
	public BigFraction[] divideAndRemainder(final BigFraction other) {
	    BigFraction[] results = new BigFraction[2];
	    results[0] = idivide(other);
	    results[1] = subtract(results[0].multiply(other));
	    return results;
	}

	/**
	 * Compute the modulus of two fractions, which is {@code x mod y := x - y * floor(x / y)}.
	 *
	 * @param y  Fraction of the modulus value.
	 * @return   Result of {@code x mod y}.
	 */
	public BigFraction modulus(final BigFraction y) {
	    return subtract(y.multiply(divide(y).floor()));
	}

	/**
	 * Return the reciprocal of this fraction (which would be <code>denom/numer</code>).
	 *
	 * @return The result of <code>1/this</code>.
	 */
	public BigFraction reciprocal() {
	    return new BigFraction(denom, numer);
	}

	/**
	 * Return this fraction taken to the exponent power.
	 *
	 * @param exponent The power to raise this fraction to.
	 * @return this<sup>exponent</sup>.
	 */
	public BigFraction pow(final int exponent) {
	    if (exponent < 0)
		return reciprocal().pow(-exponent);
	    else if (exponent == 0)
		return ONE;
	    else if (exponent == 1)
		return this;

	    // Trivial cases to avoid meaningless calculations
	    if (isZero() || equals(ONE))
		return this;

	    // Some easy optimizations for numerator or denominator of one
	    if (numer.equals(BigInteger.ONE))
		return new BigFraction(numer, denom.pow(exponent));
	    else if (denom.equals(BigInteger.ONE))
		return new BigFraction(numer.pow(exponent), denom);
	    else
		return new BigFraction(numer.pow(exponent), denom.pow(exponent));
	}

	/**
	 * Quick computation of {@code 1/2} of this value; that is {@code numer / (denom × 2)}.
	 *
	 * @return This value divided by two.
	 */
	public BigFraction oneHalf() {
	    return new BigFraction(numer, denom.shiftLeft(1));
	}

	/**
	 * Compute the square root of this (positive) fraction, up to the given precision.
	 *
	 * @param mc Precision to use to determine when to terminate the iteration.
	 * @return   New fraction which is the square root of the input, computed
	 *           to within the given precision.
	 * @throws ArithmeticException if the value is negative
	 */
	public BigFraction sqrt(final MathContext mc) {
	    if (signum() < 0)
		throw new Intl.ArithmeticException("math#math.sqrtNegative");

	    if (MathUtil.isPerfectSquare(numer) && MathUtil.isPerfectSquare(denom))
		return new BigFraction(MathUtil.isqrt(numer), MathUtil.isqrt(denom));

	    BigFraction lastResult = compareTo(ONE) > 0 ? oneHalf() : new BigFraction(numer.shiftLeft(1), denom);;
	    BigDecimal lastDecimal = lastResult.toDecimal(mc);
System.out.println("sqrt: this = " + this + ", lastResult = " + lastResult);
System.out.println("sqrt: lastDecimal = " + lastDecimal);

	    for (;;) {
		// Next iteration of Heron's method
		BigFraction nextResult = lastResult.add(this.divide(lastResult)).oneHalf();
		BigDecimal nextDecimal = nextResult.toDecimal(mc);
System.out.println("sqrt: this = " + this + ", nextResult = " + nextResult);
System.out.println("sqrt: lastDecimal = " + lastDecimal + ", nextDecimal = " + nextDecimal);
		if (nextDecimal.equals(lastDecimal))
		    break;

		lastResult = nextResult;
		lastDecimal = nextDecimal;
	    }

	    return lastResult;
	}

	/**
	 * Return the absolute value of this fraction.
	 * <p> Since the sign is normalized to be always in the numerator, just
	 * take the absolute value of the numerator.
	 *
	 * @return A new fraction that is the absolute value of the fraction.
	 */
	public BigFraction abs() {
	    return (numer.signum() < 0) ? negate() : this;
	}

	/**
	 * "Floor" function, which will be the largest integer &le; this value.
	 *
	 * @return An integral fraction &le; this value.
	 */
	public BigFraction floor() {
	    if (isWholeNumber())
		return this;

	    BigInteger intValue = numer.divide(denom);

	    return numer.signum() < 0
		? new BigFraction(I_MINUS_ONE.add(intValue))
		: new BigFraction(intValue);
	}

	/**
	 * "Ceiling" function, which will be the smallest integer &ge; this value.
	 *
	 * @return An integral fraction &ge; this value.
	 */
	public BigFraction ceil() {
	    if (isWholeNumber())
		return this;

	    BigInteger intValue = numer.divide(denom);

	    return numer.signum() > 0
		? new BigFraction(BigInteger.ONE.add(intValue))
		: new BigFraction(intValue);
	}

	/**
	 * Returns the "signum" value for this function.
	 * <p> Because we keep the values normalized, the sign and zero
	 * will always be in the numerator, so we just need to check that.
	 *
	 * @return The {@code signum} function on this fraction.
	 */
	public int signum() {
	    return numer.signum();
	}

	/**
	 * Helper method to return the LCM (Least Common Multiple) of two
	 * {@link BigInteger}s.
	 * <p><code>LCM(a, b) = (a * b) / GCD(a, b)</code>
	 *
	 * @param a	The first integer.
	 * @param b	The second integer.
	 * @return	The LCM of a, b.
	 */
	public static BigInteger lcm(final BigInteger a, final BigInteger b) {
	    BigInteger gcd = a.gcd(b);

	    if (gcd.equals(BigInteger.ZERO))
		throw new Intl.ArithmeticException("math#fraction.divideByZero");

	    return a.multiply(b).divide(gcd);
	}

	/**
	 * Return the GCD (Greatest Common Divisor) of this and the other
	 * fraction.
	 * <p><code>GCD(a/b, c/d) = GCD(a, c) / LCM(b, d)</code>
	 *
	 * @param other	The other fraction to work on.
	 * @return	The GCD of this, other.
	 */
	public BigFraction gcd(final BigFraction other) {
	    return new BigFraction(
		this.numer.gcd(other.numer),
		lcm(this.denom, other.denom));
	}

	/**
	 * Return the LCM (Least Common Multiple) of this and the other
	 * fraction.
	 * <p><code>LCM(a/b, c/d) = LCM(a, c) / GCD(b, d)</code>
	 *
	 * @param other	The other fraction to work on.
	 * @return	The LCM of this, other.
	 */
	public BigFraction lcm(final BigFraction other) {
	    return new BigFraction(
		lcm(this.numer, other.numer),
		this.denom.gcd(other.denom));
	}

	/**
	 * Return the value of this fraction truncated to the next lowest integer.
	 * <p> If {@link #isWholeNumber} would return {@code true}, then this will
	 * return that whole number, otherwise it will return the value of
	 * {@code numer / denom}, dropping any remainder.
	 *
	 * @return The value of this fraction as a whole integer, which may have
	 * chopped off any real fraction.
	 */
	public BigInteger toInteger() {
	    return isWholeNumber() ? numer : numer.divide(denom);
	}

	/**
	 * Return a new fraction that is the next lowest integer of this fraction.
	 *
	 * @return A new fraction of this value as a whole integer.
	 * @see #toInteger
	 */
	public BigFraction toIntegerFraction() {
	    return new BigFraction(toInteger());
	}

	/**
	 * Round the value of this fraction to the nearest whole integer, disregarding the sign.
	 * <p> An exact value of {@code 1/2} or larger will round up, less will round down.
	 *
	 * @return The nearest integer value to this fraction, with the same sign as the input.
	 */
	public BigFraction toNearestInteger() {
	    int sign = signum();
	    if (sign == 0)
		return this;

	    BigFraction absValue = abs();
	    BigInteger[] parts = absValue.numer.divideAndRemainder(absValue.denom);
	    BigInteger halfDenom = absValue.denom.shiftRight(1);
	    int cmp = parts[1].compareTo(halfDenom);
	    if (cmp >= 0)
		parts[0] = parts[0].add(BigInteger.ONE);

	    return new BigFraction(sign < 0 ? parts[0].negate() : parts[0]);
	}

	/**
	 * Return the value of this fraction as an exact integer if possible.
	 * <p> If {@link #isWholeNumber} would return {@code true}, then this will
	 * return that whole number, otherwise throw an exception.
	 *
	 * @return The value of this fraction as a whole integer, if possible.
	 * @throws ArithmeticException if the fraction has a non-integer part.
	 */
	public BigInteger toIntegerExact() {
	    if (isWholeNumber()) {
		return numer;
	    }
	    throw new Intl.ArithmeticException("calc#noConvertInteger", this);
	}

	/**
	 * Return the value of this fraction as an exact {@code int} if possible.
	 * <p> If {@link #isWholeNumber} would return true, then try to return
	 * the integer value in the range of a natural {@code int} if possible.
	 *
	 * @return The value of this fraction as a whole {@code int}, if possible.
	 * @throws ArithmeticException if the conversion fails.
	 */
	public int toIntExact() {
	    return toIntegerExact().intValueExact();
	}

	/**
	 * Return the value of this fraction as a decimal value, rounded to the
	 * {@link MathContext#DECIMAL128} scale.
	 *
	 * @return	The value of {@code numer / denom} as a decimal number.
	 */
	public BigDecimal toDecimal() {
	    return toDecimal(MathContext.DECIMAL128);
	}

	/**
	 * Return the value of this fraction as a decimal value, rounded to the given scale.
	 *
	 * @param mc	The {@link MathContext} used to round the result.
	 * @return	The value of {@code numer / denom} as a decimal number.
	 */
	public BigDecimal toDecimal(final MathContext mc) {
	    return new BigDecimal(numer).divide(new BigDecimal(denom), mc).stripTrailingZeros();
	}

	/**
	 * Compare this fractional value with another one.
	 *
	 * @param other	The fraction to compare to.
	 * @return	{@code < 0} if this is less than other,
	 *		{@code == 0} if this is equal to other,
	 *		{@code > 0} if this is greater than other.
	 */
	@Override
	public int compareTo(final BigFraction other) {
	    // Put over common denominator, as in:
	    // n1 / d1 cmp n2 / d2 ->  (n1 * d2) / (d1 * d2) cmp (n2 * d1) / (d1 * d2)
	    BigInteger n1a = this.numer.multiply(other.denom);
	    BigInteger n2a = other.numer.multiply(this.denom);

	    return n1a.compareTo(n2a);
	}

	/**
	 * Internal formatter for the "unproper" form.
	 *
	 * @param sep	Whether to use separators.
	 * @param space	Whether to add spaces around "/".
	 * @return	The regular string value (<code><i>numer</i> / <i>denom</i></code>,
	 *		or <code><i>numer</i>/<i>denom</i></code>).
	 */
	private String internalToString(final boolean sep, final boolean space) {
	    if (sep)
		return String.format(space ? REGULAR_FORMAT : CONDENSED_FORMAT,
			Num.formatWithSeparators(numer), Num.formatWithSeparators(denom));
	    else
		return String.format(space ? REGULAR_FORMAT : CONDENSED_FORMAT, numer, denom);
	}

	/**
	 * Return a string of this value in whole number plus fraction form.
	 * <p> The fraction is maintained in strictly rational form of {@code numerator / denominator },
	 * while this function will return the fraction in proper form ({@code numerator < denominator})
	 * plus the whole number.
	 *
	 * @return	A string in the form of a whole number plus the fraction.
	 */
	public String toProperString() {
	    return toProperString(false, false);
	}

	/**
	 * Return a string of this value in whole number plus fraction form, with optional separators.
	 * <p> The fraction is maintained in strictly rational form of {@code numerator / denominator },
	 * while this function will return the fraction in proper form ({@code numerator < denominator})
	 * plus the whole number.
	 *
	 * @param sep	Whether to use separators.
	 * @param space	Whether to add spaces around "/" in the fractional part.
	 * @return	A string in the form of a whole number plus the fraction.
	 */
	public String toProperString(final boolean sep, final boolean space) {
	    if (isWholeNumber()) {
		return sep ? Num.formatWithSeparators(numer) : numer.toString();
	    }
	    else if (numer.abs().compareTo(denom) >= 0) {
		BigInteger[] results = numer.divideAndRemainder(denom);
		if (results[1].equals(BigInteger.ZERO))
		    return sep ? Num.formatWithSeparators(results[0]) : results[0].toString();
		else if (sep)
		    return String.format(space ? PROPER_EXPANDED_FORMAT : PROPER_FORMAT,
				Num.formatWithSeparators(results[0]),
				Num.formatWithSeparators(results[1].abs()),
				Num.formatWithSeparators(denom));
		else
		    return String.format(space ? PROPER_EXPANDED_FORMAT : PROPER_FORMAT,
				results[0], results[1].abs(), denom);
	    }
	    return internalToString(sep, space);
	}

	/**
	 * Return a string in the form of <code>"<i>numer</i>/<i>denom</i>"</code>,
	 * unless the {@link #alwaysProper} flag is set, in which case call
	 * {@link #toProperString(boolean,boolean)}.
	 *
	 * @return	The string form of this fraction.
	 */
	@Override
	public String toString() {
	    return alwaysProper ? toProperString(false, false) : internalToString(false, true);
	}

	/**
	 * Return a string in the form of <code>"<i>numer</i>/<i>denom</i>"</code>,
	 * unless the {@link #alwaysProper} flag is set, in which case call
	 * {@link #toProperString(boolean,boolean)}.
	 *
	 * @param sep	Whether or not to format with separators.
	 * @param space	Whether or not to add space around "/" for improper fractions only;
	 *		"alwaysProper" fractions will not respect this flag (same as {@link #toString})..
	 * @return	The string form of this fraction with optional separators.
	 * @see #toString
	 */
	public String toFormatString(final boolean sep, final boolean space) {
	    return alwaysProper ? toProperString(sep, false) : internalToString(sep, space);
	}

	/**
	 * Return a hash code of this value.
	 *
	 * @return "Unique" hash value for this fraction.
	 */
	@Override
	public int hashCode() {
	    byte[] n = numer.toByteArray();
	    byte[] d = denom.toByteArray();
	    return 31 ^ Arrays.hashCode(n) ^ Arrays.hashCode(d);
	}

	/**
	 * @return Whether this fraction equals the other one.
	 *
	 * @param other The other fraction to compare to.
	 */
	@Override
	public boolean equals(final Object other) {
	    if (other == null || !(other instanceof BigFraction))
		return false;

	    BigFraction otherFrac = (BigFraction)other;

	    // If comparing to ourselves, then obviously true
	    if (this == otherFrac)
		return true;

	    // Since these are kept normalized, then we just need to compare
	    // the numerators and denominators directly.
	    return this.numer.equals(otherFrac.numer) && this.denom.equals(otherFrac.denom);
	}

}
