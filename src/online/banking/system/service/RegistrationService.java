package online.banking.system.service;

import online.banking.system.account.Account;
import online.banking.system.account.AccountFactory;
import online.banking.system.dao.AccountDAO;
import online.banking.system.dao.CustomerDAO;
import online.banking.system.dao.TransactionDAO;
import online.banking.system.dao.UserDAO;
import online.banking.system.db.DBConnection;
import online.banking.system.exception.BankException;
import online.banking.system.exception.DatabaseException;
import online.banking.system.exception.InvalidInputException;
import online.banking.system.model.AccountStatus;
import online.banking.system.model.AccountType;
import online.banking.system.model.Customer;
import online.banking.system.model.Role;
import online.banking.system.model.Transaction;
import online.banking.system.model.TransactionType;
import online.banking.system.util.MoneyUtil;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Opens a new bank account. Four tables are written:
 *   users -> customers -> accounts -> transactions (initial deposit)
 * All four happen in ONE database transaction: if any step fails, rollback()
 * undoes the others, so there is never a user without an account.
 */
public class RegistrationService {

    private final UserDAO userDAO;
    private final CustomerDAO customerDAO;
    private final AccountDAO accountDAO;
    private final TransactionDAO transactionDAO;

    public RegistrationService() {
        this(new UserDAO(), new CustomerDAO(), new AccountDAO(), new TransactionDAO());
    }

    /** Constructor injection makes DAO dependencies explicit and replaceable in tests. */
    public RegistrationService(UserDAO userDAO, CustomerDAO customerDAO,
                               AccountDAO accountDAO, TransactionDAO transactionDAO) {
        this.userDAO = java.util.Objects.requireNonNull(userDAO);
        this.customerDAO = java.util.Objects.requireNonNull(customerDAO);
        this.accountDAO = java.util.Objects.requireNonNull(accountDAO);
        this.transactionDAO = java.util.Objects.requireNonNull(transactionDAO);
    }

    /** @return the new account number */
    public String openAccount(Customer details, String username, String password,
                              AccountType type, BigDecimal initialDeposit) throws BankException {

        BigDecimal minimum = AccountFactory.minimumOpeningDeposit(type);
        if (initialDeposit.compareTo(minimum) < 0) {
            throw new InvalidInputException("A " + type + " account needs an opening deposit of at least "
                    + MoneyUtil.format(minimum) + ".");
        }
        if (userDAO.usernameExists(username)) {
            throw new InvalidInputException("Username '" + username + "' is already taken. Please choose another.");
        }

        String accountNo = AccountNumberGenerator.generate();
        Connection con = null;
        try {
            con = DBConnection.getInstance().getConnection();
            con.setAutoCommit(false);                                     // BEGIN

            int userId = userDAO.insert(con, username, password, Role.CUSTOMER, details.getName());
            customerDAO.insert(con, userId, details);

            Account account = AccountFactory.create(type, accountNo, userId,
                    initialDeposit, AccountStatus.PENDING, null);
            accountDAO.insert(con, account);

            transactionDAO.insert(con, new Transaction(accountNo, TransactionType.DEPOSIT,
                    initialDeposit, initialDeposit, "Initial deposit - account opening"));

            con.commit();                                                 // COMMIT
            return accountNo;
        } catch (SQLException e) {
            DBConnection.rollbackQuietly(con);                            // ROLLBACK
            throw new DatabaseException("Could not open the account: " + e.getMessage(), e);
        } finally {
            DBConnection.closeQuietly(con);
        }
    }
}
