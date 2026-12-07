package utils;

import java.util.Scanner;

/** Input and format validation helpers used by the console application. */
public final class ValidationUtils {
    // Requires a letter first and at least one more non-whitespace name character.
    private static final String NAME_PATTERN = "[A-Za-z][A-Za-z\\s'-]*[A-Za-z'-][A-Za-z\\s'-]*";
    // The lookahead requires seven digits; the main expression restricts all characters.
    private static final String CONTACT_PATTERN = "(?=(?:\\D*\\d){7})[+\\d\\s()\\-]+";

    /** Input formats supported by {@link #validateInput(String, InputType)}. */
    public enum InputType {
        String,
        Integer
    }

    /*@ private normal_behavior
      @ assignable \nothing;
      @ ensures true;
      @*/
    private ValidationUtils() {
        // Utility class; instances are not needed.
    }

    /**
     * Repeatedly prompts until an integer within the inclusive range is entered.
     * The method may continue waiting while input is invalid.
     */
    /*@ public behavior
      @ requires scanner != null;
      @ requires prompt != null;
      @ requires min <= max;
      @ assignable \everything;
      @ ensures min <= \result && \result <= max;
      @ diverges true;
      @ also
      @ public exceptional_behavior
      @ requires scanner != null && prompt != null && min > max;
      @ signals_only IllegalArgumentException;
      @*/
    public static int getIntInput(Scanner scanner, String prompt, int min, int max) {
        if (min > max) {
            throw new IllegalArgumentException("Minimum value must not exceed maximum value.");
        }

        //@ loop_writes \everything;
        while (true) {
            System.out.print(prompt);
            try {
                int input = Integer.parseInt(scanner.nextLine().trim());
                if (input >= min && input <= max) {
                    return input;
                }
                System.out.println("✗ Please enter a number between " + min + " and " + max);
            } catch (NumberFormatException e) {
                System.out.println("✗ Invalid input. Please enter a valid number.");
            }
        }
    }

    /**
     * Repeatedly prompts until a finite number greater than or equal to {@code min}
     * is entered. A dollar sign may appear anywhere in the input and is removed.
     */
    /*@ public behavior
      @ requires scanner != null;
      @ requires prompt != null;
      @ requires !Double.isNaN(min) && !Double.isInfinite(min);
      @ assignable \everything;
      @ ensures \result >= min;
      @ ensures !Double.isNaN(\result) && !Double.isInfinite(\result);
      @ diverges true;
      @ also
      @ public exceptional_behavior
      @ requires scanner != null && prompt != null
      @     && (Double.isNaN(min) || Double.isInfinite(min));
      @ signals_only IllegalArgumentException;
      @*/
    public static double getDoubleInput(Scanner scanner, String prompt, double min) {
        if (Double.isNaN(min) || Double.isInfinite(min)) {
            throw new IllegalArgumentException("Minimum value must be finite.");
        }

        //@ loop_writes \everything;
        while (true) {
            System.out.print(prompt);
            try {
                double input = Double.parseDouble(scanner.nextLine().trim().replace("$", ""));
                if (Double.isFinite(input) && input >= min) {
                    return input;
                }
                System.out.println("✗ Amount must be finite and at least $" + String.format("%.2f", min));
            } catch (NumberFormatException e) {
                System.out.println("✗ Invalid input. Please enter a valid amount.");
            }
        }
    }

    /**
     * Checks a non-empty string or an integer accepted by {@link Integer#parseInt(String)}
     * after trimming. Null input and a null type are invalid.
     */
    /*@ public behavior
      @ assignable \nothing;
      @ ensures input == null || type == null ==> !\result;
      @ ensures type == InputType.String ==>
      @     (\result <==> (input != null && input.matches("(?s).*[^\\x00-\\x20].*")));
      @ ensures type == InputType.Integer ==>
      @     (\result <==> isIntegerText(input));
      @*/
    public static /*@ pure @*/ boolean validateInput(/*@ nullable @*/ String input, /*@ nullable @*/ InputType type) {
        if (type == null) {
            return false;
        }

        switch (type) {
            case String:
                return input != null && input.matches("(?s).*[^\\x00-\\x20].*");
            case Integer:
                return isIntegerText(input);
            default:
                return false;
        }
    }

    /** Returns the trimmed next line from the scanner. */
    /*@ public behavior
      @ requires scanner != null;
      @ requires prompt != null;
      @ assignable \everything;
      @ ensures \result != null;
      @ ensures \result.length() == 0
      @     || (\result.charAt(0) > ' '
      @         && \result.charAt(\result.length() - 1) > ' ');
      @*/
    public static String getStringInput(Scanner scanner, String prompt) {
        System.out.print(prompt);
        return scanner.nextLine().trim();
    }

    /** Reads one answer; only Y, ignoring case and surrounding whitespace, confirms. */
    /*@ public behavior
      @ requires scanner != null;
      @ requires prompt != null;
      @ assignable scanner._$scannerState, System.out.outputText;
      @ ensures \result <==> isAffirmative(scanner.lastLine);
      @*/
    public static boolean getConfirmation(Scanner scanner, String prompt) {
        System.out.print(prompt + " (Y/N): ");
        return isAffirmative(scanner.nextLine());
    }

    /*@ private behavior
      @ assignable \nothing;
      @ ensures \result <==> (answer != null
      @     && answer.matches("(?i)[\\x00-\\x20]*y[\\x00-\\x20]*"));
      @*/
    private /*@ spec_public @*/ static /*@ spec_pure @*/ boolean isAffirmative(/*@ nullable @*/ String answer) {
        return answer != null && answer.matches("(?i)[\\x00-\\x20]*y[\\x00-\\x20]*");
    }

    /*@ public behavior
      @ assignable \nothing;
      @ ensures \result <==> (accountNumber != null
      @     && accountNumber.length() == 6
      @     && accountNumber.charAt(0) == 'A'
      @     && accountNumber.charAt(1) == 'C'
      @     && accountNumber.charAt(2) == 'C'
      @     && accountNumber.charAt(3) >= '0' && accountNumber.charAt(3) <= '9'
      @     && accountNumber.charAt(4) >= '0' && accountNumber.charAt(4) <= '9'
      @     && accountNumber.charAt(5) >= '0' && accountNumber.charAt(5) <= '9');
      @*/
    public static /*@ pure @*/ boolean isValidAccountNumber(/*@ nullable @*/ String accountNumber) {
        return accountNumber != null
                && accountNumber.length() == 6
                && accountNumber.charAt(0) == 'A'
                && accountNumber.charAt(1) == 'C'
                && accountNumber.charAt(2) == 'C'
                && isDigit(accountNumber.charAt(3))
                && isDigit(accountNumber.charAt(4))
                && isDigit(accountNumber.charAt(5));
    }

    /*@ public behavior
      @ assignable \nothing;
      @ ensures \result <==> (transactionId != null
      @     && transactionId.length() == 6
      @     && transactionId.charAt(0) == 'T'
      @     && transactionId.charAt(1) == 'X'
      @     && transactionId.charAt(2) == 'N'
      @     && transactionId.charAt(3) >= '0' && transactionId.charAt(3) <= '9'
      @     && transactionId.charAt(4) >= '0' && transactionId.charAt(4) <= '9'
      @     && transactionId.charAt(5) >= '0' && transactionId.charAt(5) <= '9');
      @*/
    public static /*@ pure @*/ boolean isValidTransactionId(/*@ nullable @*/ String transactionId) {
        return transactionId != null
                && transactionId.length() == 6
                && transactionId.charAt(0) == 'T'
                && transactionId.charAt(1) == 'X'
                && transactionId.charAt(2) == 'N'
                && isDigit(transactionId.charAt(3))
                && isDigit(transactionId.charAt(4))
                && isDigit(transactionId.charAt(5));
    }

    /*@ public normal_behavior
      @ assignable \nothing;
      @ ensures \result <==> (isRegularCustomerId(customerId) || isValidManagerId(customerId));
      @*/
    public static /*@ pure @*/ boolean isValidCustomerId(/*@ nullable @*/ String customerId) {
        return isRegularCustomerId(customerId) || isValidManagerId(customerId);
    }

    /*@ public normal_behavior
      @ assignable \nothing;
      @ ensures \result <==> (managerId != null
      @     && managerId.length() == 8
      @     && managerId.charAt(0) == 'M'
      @     && managerId.charAt(1) == 'G'
      @     && managerId.charAt(2) == 'R'
      @     && managerId.charAt(3) >= '0' && managerId.charAt(3) <= '9'
      @     && managerId.charAt(4) >= '0' && managerId.charAt(4) <= '9'
      @     && managerId.charAt(5) >= '0' && managerId.charAt(5) <= '9'
      @     && managerId.charAt(6) >= '0' && managerId.charAt(6) <= '9'
      @     && managerId.charAt(7) >= '0' && managerId.charAt(7) <= '9');
      @*/
    public static /*@ pure @*/ boolean isValidManagerId(/*@ nullable @*/ String managerId) {
        return managerId != null
                && managerId.length() == 8
                && managerId.charAt(0) == 'M'
                && managerId.charAt(1) == 'G'
                && managerId.charAt(2) == 'R'
                && isDigit(managerId.charAt(3))
                && isDigit(managerId.charAt(4))
                && isDigit(managerId.charAt(5))
                && isDigit(managerId.charAt(6))
                && isDigit(managerId.charAt(7));
    }

    /** Repeats until it reads an account ID, returning it uppercased and trimmed. */
    /*@ public behavior
      @ requires scanner != null;
      @ requires prompt != null;
      @ assignable \everything;
      @ ensures isValidAccountNumber(\result);
      @ diverges true;
      @*/
    public static String getAccountNumberInput(Scanner scanner, String prompt) {
        //@ loop_writes \everything;
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            if (input.length() == 6 && input.substring(0, 3).matches("(?i)ACC")) {
                input = "ACC" + input.substring(3);
            }
            if (isValidAccountNumber(input)) {
                return input;
            }
            System.out.println("✗ Invalid account number. Format: ACC### (e.g., ACC001)");
        }
    }

    /** Repeats until it reads a manager ID, returning it uppercased and trimmed. */
    /*@ public behavior
      @ requires scanner != null;
      @ requires prompt != null;
      @ assignable \everything;
      @ ensures isValidManagerId(\result);
      @ diverges true;
      @*/
    public static String getManagerIdInput(Scanner scanner, String prompt) {
        //@ loop_writes \everything;
        while (true) {
            System.out.print(prompt);
            String input = scanner.nextLine().trim();
            if (input.length() == 8 && input.substring(0, 3).matches("(?i)MGR")) {
                input = "MGR" + input.substring(3);
            }
            if (isValidManagerId(input)) {
                return input;
            }
            System.out.println("✗ Invalid manager ID. Format: MGR##### (e.g., MGR00001)");
        }
    }

    /*@ public normal_behavior
      @ assignable \nothing;
      @ ensures \result <==> (Double.isFinite(amount) && amount > 0);
      @*/
    public static /*@ pure @*/ boolean isPositiveAmount(double amount) {
        return Double.isFinite(amount) && amount > 0;
    }

    /*@ public normal_behavior
      @ assignable \nothing;
      @ ensures \result <==> (age >= 18 && age <= 120);
      @*/
    public static /*@ pure @*/ boolean isValidAge(int age) {
        return age >= 18 && age <= 120;
    }

    /*@ public behavior
      @ assignable \nothing;
      @ ensures \result <==> (name != null
      @     && name.matches("[A-Za-z][A-Za-z\\s'-]*[A-Za-z'-][A-Za-z\\s'-]*"));
      @*/
    public static /*@ pure @*/ boolean isValidName(/*@ nullable @*/ String name) {
        return name != null && name.matches(NAME_PATTERN);
    }

    /*@ public behavior
      @ assignable \nothing;
      @ ensures \result <==> (contact != null
      @     && contact.matches("(?=(?:\\D*\\d){7})[+\\d\\s()\\-]+"));
      @*/
    public static /*@ pure @*/ boolean isValidContact(/*@ nullable @*/ String contact) {
        return contact != null && contact.matches(CONTACT_PATTERN);
    }

    /*@ private normal_behavior
      @ assignable \nothing;
      @ ensures \result <==> (digit >= '0' && digit <= '9');
      @*/
    private static /*@ pure @*/ boolean isDigit(char digit) {
        return digit >= '0' && digit <= '9';
    }

    /** Checks the CUST##### format. */
    /*@ private normal_behavior
      @ assignable \nothing;
      @ ensures \result <==> (customerId != null
      @     && customerId.length() == 9
      @     && customerId.charAt(0) == 'C'
      @     && customerId.charAt(1) == 'U'
      @     && customerId.charAt(2) == 'S'
      @     && customerId.charAt(3) == 'T'
      @     && isDigit(customerId.charAt(4))
      @     && isDigit(customerId.charAt(5))
      @     && isDigit(customerId.charAt(6))
      @     && isDigit(customerId.charAt(7))
      @     && isDigit(customerId.charAt(8)));
      @*/
    private /*@ spec_public @*/ static /*@ pure @*/ boolean isRegularCustomerId(/*@ nullable @*/ String customerId) {
        return customerId != null
                && customerId.length() == 9
                && customerId.charAt(0) == 'C'
                && customerId.charAt(1) == 'U'
                && customerId.charAt(2) == 'S'
                && customerId.charAt(3) == 'T'
                && isDigit(customerId.charAt(4))
                && isDigit(customerId.charAt(5))
                && isDigit(customerId.charAt(6))
                && isDigit(customerId.charAt(7))
                && isDigit(customerId.charAt(8));
    }

    /** True exactly when Integer.parseInt accepts the trimmed input. */
    /*@ private normal_behavior
      @ assignable \nothing;
      @ ensures \result <==> (input != null && Integer.parseable(input.trim(), 10));
      @*/
    private /*@ spec_public @*/ static /*@ pure @*/ boolean isIntegerText(/*@ nullable @*/ String input) {
        if (input == null) {
            return false;
        }

        try {
            Integer.parseInt(input.trim());
            return true;
        } catch (NumberFormatException e) {
            return false;
        }
    }
}
