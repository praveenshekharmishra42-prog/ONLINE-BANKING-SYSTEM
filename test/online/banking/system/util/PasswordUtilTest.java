package online.banking.system.util;

/** Dependency-free repeatable smoke tests; run with the README test command. */
public final class PasswordUtilTest {
    public static void main(String[] args) {
        String salt1 = PasswordUtil.generateSalt();
        String salt2 = PasswordUtil.generateSalt();
        check(!salt1.equals(salt2), "salts must be unique");
        String hash = PasswordUtil.hash("CorrectHorse!42", salt1);
        check(hash.startsWith("PBKDF2$"), "new hashes must identify PBKDF2");
        check(PasswordUtil.verify("CorrectHorse!42", salt1, hash), "correct password accepted");
        check(!PasswordUtil.verify("wrong", salt1, hash), "wrong password rejected");
        check(!PasswordUtil.verify("CorrectHorse!42", salt2, hash), "wrong salt rejected");
        check(PasswordUtil.needsUpgrade("legacy-sha256-hash"), "legacy hash marked for upgrade");
        check(!PasswordUtil.needsUpgrade(hash), "PBKDF2 hash needs no upgrade");
        System.out.println("PASS: PasswordUtilTest (6 checks)");
    }
    private static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
