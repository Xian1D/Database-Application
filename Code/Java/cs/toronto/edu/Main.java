package cs.toronto.edu;

import java.util.List;
import java.util.Scanner;
import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;

public class Main {

    private static final UserManager userManager = new UserManager();
    private static final PortfolioManager portfolioManager = new PortfolioManager();
    private static final TransactionManager transactionManager = new TransactionManager();
    private static final StockDataManager stockDataManager = new StockDataManager();
    private static final StockListManager stockListManager = new StockListManager();
    private static final FriendManager friendManager = new FriendManager();
    private static final CashManager cashManager = new CashManager();
    private static final ForecastManager forecastManager = new ForecastManager();
    private static final StockListStatsManager stockListStats = new StockListStatsManager();
    private static final ReviewManager reviewManager = new ReviewManager();


    public static void main(String[] args) {

        System.out.println("========================================");
        System.out.println("   Welcome to CSCC43 Final Project :)  ");
        System.out.println("============What you can do?============");
        System.out.println(" - Manage portfolios and cash accounts");
        System.out.println(" - View statistics, history, and forecasts");
        System.out.println(" - Share stock lists and write reviews");
        System.out.println(" - Add friends and discuss strategies");
        System.out.println("Connecting to database...");

        try {
            DatabaseConnection.getConnection().close();
            System.out.println("Database connection OK!");
        } catch (Exception e) {
            System.err.println("Failed to connect to database!");
            e.printStackTrace();
            return;
        }

        Scanner scanner = new Scanner(System.in);

        while (true) {
            System.out.println();
            System.out.println("========= Main Menu =========");
            System.out.println("1. Register");
            System.out.println("2. Login");
            System.out.println("3. Exit");
            System.out.print("Choose: ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    handleRegister(scanner);
                    break;
                case "2":
                    handleLogin(scanner);
                    break;
                case "3":
                    System.out.println("Bye!");
                    scanner.close();
                    return;
                default:
                    System.out.println("Invalid choice, please try again.");
            }
        }
    }

    // Main Menu

    private static void handleRegister(Scanner scanner) {
        System.out.print("Enter username: ");
        String username = scanner.nextLine().trim();

        System.out.print("Enter password: ");
        String password = scanner.nextLine().trim();

        int newId = userManager.registerUser(username, password);
        if (newId > 0) {
            System.out.println("Register success! Your user_id = " + newId);
        } else {
            System.out.println("Register failed.");
        }
    }

    private static void handleLogin(Scanner scanner) {
        System.out.print("Username: ");
        String username = scanner.nextLine().trim();

        System.out.print("Password: ");
        String password = scanner.nextLine().trim();

        int userId = userManager.loginUser(username, password);
        if (userId > 0) {
            System.out.println("Login success. Welcome, " + username + " (user_id=" + userId + ")");
            runUserMenu(scanner, userId);
        } else {
            System.out.println("Login failed.");
        }
    }

    // User Menu

    private static void runUserMenu(Scanner scanner, int userId) {
        while (true) {
            System.out.println();
            System.out.println("========= User Menu =========");
            System.out.println("1. Portfolios");
            System.out.println("2. Stock Lists");
            System.out.println("3. Stocks");
            System.out.println("4. Friends");
            System.out.println("5. Logout");
            System.out.print("Choose: ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    runPortfoliosMenu(scanner, userId);
                    break;
                case "2":
                    runStockListsMenu(scanner, userId);
                    break;
                case "3":
                    runStocksMenu(scanner, userId);
                    break;
                case "4":
                    runFriendsMenu(scanner, userId);
                    break;
                case "5":
                    System.out.println("Logout.");
                    return;
                default:
                    System.out.println("Invalid choice, please try again.");
            }
        }
    }

    // Portfolio Menu

    private static void runPortfoliosMenu(Scanner scanner, int userId) {
        while (true) {
            System.out.println();
            System.out.println("=== Portfolios Menu ===");
            System.out.println("1. View my portfolios");
            System.out.println("2. Create a new portfolio");
            System.out.println("3. Record a transaction");
            System.out.println("4. View transactions for a portfolio");
            System.out.println("5. Deposit Cash");
            System.out.println("6. View Cash Balance");
            System.out.println("7. Withdraw Cash");
            System.out.println("8. View Portfolio Summary");
            System.out.println("9. View historical prices for a holding");
            System.out.println("10. View Portfolio Statistics");
            System.out.println("11. Future Price Prediction for a holding");
            System.out.println("12. Delete a portfolio");
            System.out.println("13. Transfer cash between portfolios");
            System.out.println("14. Back");
            System.out.print("Choose: ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    portfolioManager.showPortfolios(userId);
                    break;
                case "2":
                    System.out.print("Enter portfolio name: ");
                    String name = scanner.nextLine().trim();
                    int proId = portfolioManager.createPortfolio(userId, name);
                    if (proId > 0) {
                        System.out.println("Portfolio created with pro_id = " + proId);
                    } else {
                        System.out.println("Failed to create portfolio.");
                    }
                    break;
                case "3":
                    handleRecordTransaction(scanner);
                    break;
                case "4":
                    handleShowTransactions(scanner);
                    break;
                case "5":
                    handleDepositCash(scanner);
                    break;
                case "6":
                    handleViewCashBalance(scanner);
                    break;
                case "7":
                    handleWithdrawCash(scanner);
                    break;
                case "8":
                    handleViewPortfolioSummary(scanner);
                    break;
                case "9":
                    showHistoricalPrices(userId);
                    break;
                case "10":
                    handlePortfolioStatistics(scanner);
                    break;
                case "11":
                    System.out.print("Enter portfolio id (pro_id): ");
                        int pidFuture = readIntSafe(scanner);
                        try {
                            forecastManager.showFuturePricesForHoldingInteractive(pidFuture, scanner);
                        } catch (Exception e) {
                            System.err.println("Error while predicting future prices: " + e.getMessage());
                        }
                    break;
                case "12":
                    handleDeletePortfolio(scanner, userId);
                    break;
                case "13":
                    handleTransferCash(scanner, userId);
                    break;
                case "14":
                    return;
                default:
                    System.out.println("Invalid choice, please try again.");
            }
        }
    }

    private static void handleRecordTransaction(Scanner scanner) {
        try {
            System.out.print("Enter portfolio id (pro_id): ");
            int proId = Integer.parseInt(scanner.nextLine().trim());

            System.out.print("Enter type (BUY/SELL): ");
            String type = scanner.nextLine().trim();

            System.out.print("Enter stock symbol: ");
            String symbol = scanner.nextLine().trim();

            System.out.print("Enter shares (positive integer): ");
            int shares = Integer.parseInt(scanner.nextLine().trim());

            System.out.print("Enter price per share: ");
            String priceStr = scanner.nextLine().trim();
            BigDecimal price = new BigDecimal(priceStr);


            transactionManager.recordTransaction(proId, type, symbol, shares, price);

        } catch (NumberFormatException e) {
            System.out.println("Invalid number input, transaction aborted.");
        }
    }

    private static void handleShowTransactions(Scanner scanner) {
        try {
            System.out.print("Enter portfolio id (pro_id) to view transactions: ");
            int proId = Integer.parseInt(scanner.nextLine().trim());
            transactionManager.showTransactions(proId);
        } catch (NumberFormatException e) {
            System.out.println("Invalid pro_id.");
        }
    }

    private static void handleDepositCash(Scanner scanner) {
        try {
            System.out.print("Enter portfolio id (pro_id): ");
            int proId = Integer.parseInt(scanner.nextLine().trim());
            System.out.print("Enter deposit amount: ");
            double amount = Double.parseDouble(scanner.nextLine().trim());
            cashManager.depositToPortfolio(proId, amount);
        } catch (NumberFormatException e) {
            System.out.println("Invalid number input.");
        }
    }

    private static void handleViewCashBalance(Scanner scanner) {
        try {
            System.out.print("Enter portfolio id (pro_id): ");
            int proId = Integer.parseInt(scanner.nextLine().trim());
            cashManager.viewCashBalanceByPortfolio(proId);
        } catch (NumberFormatException e) {
            System.out.println("Invalid pro_id.");
        }
    }

    private static void handleWithdrawCash(Scanner scanner) {
        try {
            System.out.print("Enter portfolio id (pro_id): ");
            int proId = Integer.parseInt(scanner.nextLine().trim());
            System.out.print("Enter withdraw amount: ");
            double amount = Double.parseDouble(scanner.nextLine().trim());
            cashManager.withdrawFromPortfolio(proId, amount);
        } catch (NumberFormatException e) {
            System.out.println("Invalid number input.");
        }
    }

    private static void handleViewPortfolioSummary(Scanner scanner) {
        try {
            System.out.print("Enter portfolio id (pro_id) to view summary: ");
            int proId = Integer.parseInt(scanner.nextLine().trim());
            portfolioManager.showPortfolioSummary(proId);
        } catch (NumberFormatException e) {
            System.out.println("Invalid pro_id.");
        }
    }

    private static void handleDeletePortfolio(Scanner sc, int userId) {
        System.out.print("Enter portfolio id (pro_id) to delete: ");
        int proId = Integer.parseInt(sc.nextLine().trim());

        boolean ok = portfolioManager.deletePortfolio(userId, proId);
        if (ok) {
                System.out.println("Portfolio deleted.");
        } else {
                System.out.println("Failed to delete portfolio.");
        }
    }

    private static void handleTransferCash(Scanner scanner, int userId) {
        System.out.print("Enter source portfolio id (pro_id): ");
        int fromProId = Integer.parseInt(scanner.nextLine().trim());

        System.out.print("Enter target portfolio id (pro_id): ");
        int toProId = Integer.parseInt(scanner.nextLine().trim());

        System.out.print("Enter amount to transfer: ");
        double amount = Double.parseDouble(scanner.nextLine().trim());

        PortfolioManager pm = new PortfolioManager();
        pm.transferCash(userId, fromProId, toProId, amount);
    }



    // Stock List Menu

    private static void runStockListsMenu(Scanner scanner, int userId) {
        while (true) {
            System.out.println();
            System.out.println("=== Stock Lists Menu ===");
            System.out.println("1. View my stock lists");
            System.out.println("2. Create a new stock list");
            System.out.println("3. Add symbol to a list");
            System.out.println("4. Remove symbol from a list");
            System.out.println("5. View one list (with items)");
            System.out.println("6. Stock list statistics");
            System.out.println("7. Share a stock list");
            System.out.println("8. View accessible stock lists");
            System.out.println("9. Manage reviews for a stock list");
            System.out.println("10. Delete a stock list");
            System.out.println("11. Back");
            System.out.print("Choose: ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    stockListManager.viewMyLists(userId);
                    break;
                case "2":
                    System.out.print("Enter visibility (e.g., public/private): ");
                    String visibility = scanner.nextLine().trim();
                    int slId = stockListManager.createStockList(userId, visibility);
                    if (slId > 0) {
                        System.out.println("Created stock list with sl_id = " + slId);
                    } else {
                        System.out.println("Failed to create stock list.");
                    }
                    break;
                case "3":
                    handleAddSymbolToList(scanner, userId);
                    break;
                case "4":
                    handleRemoveSymbolFromList(scanner, userId);
                    break;
                case "5":
                    handleViewListDetails(scanner, userId);
                    break;
                case "6":
                    System.out.print("Enter stock list id (sl_id): ");
                    try {
                        slId = Integer.parseInt(scanner.nextLine().trim());
                    } catch (NumberFormatException e) {
                        System.out.println("Invalid sl_id.");
                        break;
                    }

                    System.out.print("Enter start date (YYYY-MM-DD): ");
                    String s1 = scanner.nextLine().trim();
                    System.out.print("Enter end date (YYYY-MM-DD): ");
                    String s2 = scanner.nextLine().trim();
                    try {
                        java.time.LocalDate start = java.time.LocalDate.parse(s1);
                        java.time.LocalDate end   = java.time.LocalDate.parse(s2);
                        stockListStats.printStatsForStockList(slId, start, end);
                        System.out.println();
                        stockListStats.printCovCorrMatrixForStockList(slId, start, end);
                    } catch (Exception e) {
                        System.out.println("Invalid date format, please use YYYY-MM-DD.");
                    }
                    break;
                case "7":
                    stockListManager.shareStockListInteractive(userId, scanner);
                    break;
                case "8":
                    stockListManager.viewAccessibleStockLists(userId);
                    break;
                case "9":
                    System.out.print("Enter stock list id (sl_id) to manage reviews: ");
                    int slIdForReview = readIntSafe(scanner);
                    if (slIdForReview <= 0) {
                        System.out.println("Invalid sl_id.");
                        break;
                    }
                    runReviewMenuForList(scanner, userId, slIdForReview, reviewManager);
                    break;
                case "10":
                    handleDeleteStockList(scanner, userId);
                    break;
                case "11":
                    return;
                default:
                    System.out.println("Invalid choice, please try again.");
            }
        }
    }

    private static void handleAddSymbolToList(Scanner scanner, int userId) {
        try {
            System.out.print("Enter list id (sl_id): ");
            int slId = Integer.parseInt(scanner.nextLine().trim());
            System.out.print("Enter stock symbol to add: ");
            String symbol = scanner.nextLine().trim();
            stockListManager.addSymbolToList(userId, slId, symbol);
        } catch (NumberFormatException e) {
            System.out.println("Invalid sl_id.");
        }
    }

    private static void handleRemoveSymbolFromList(Scanner scanner, int userId) {
        try {
            System.out.print("Enter list id (sl_id): ");
            int slId = Integer.parseInt(scanner.nextLine().trim());
            System.out.print("Enter stock symbol to remove: ");
            String symbol = scanner.nextLine().trim();
            stockListManager.removeSymbolFromList(userId, slId, symbol);
        } catch (NumberFormatException e) {
            System.out.println("Invalid sl_id.");
        }
    }

    private static void handleViewListDetails(Scanner scanner, int userId) {
        try {
            System.out.print("Enter list id (sl_id) to view: ");
            int slId = Integer.parseInt(scanner.nextLine().trim());
            stockListManager.viewListDetails(userId, slId);
        } catch (NumberFormatException e) {
            System.out.println("Invalid sl_id.");
        }
    }

    private static void handleDeleteStockList(Scanner scanner, int userId) {
        stockListManager.listMyStockLists(userId);

        System.out.print("Enter sl_id to delete (0 to cancel): ");
        int slId = readIntSafe(scanner);

        if (slId == 0) {
                System.out.println("Cancel deleting stock list.");
                return;
        }

        stockListManager.deleteStockList(slId, userId);
    }


    // Stock Menu

    private static void runStocksMenu(Scanner scanner, int userId) {
        while (true) {
            System.out.println();
            System.out.println("=== Stocks Menu ===");
            System.out.println("1. Add Stock / Insert New Daily Stock Information");
            System.out.println("2. Delete Stock / Remove Daily Stock Information");
            System.out.println("3. View Specific Stock Information");
            System.out.println("4. Update Stock Information");
            System.out.println("5. View All Stocks");
            System.out.println("6. View latest prices for ALL symbols");
            System.out.println("7. View historical prices for ALL symbols (by interval)");
            System.out.println("8. Back");
            System.out.print("Choose: ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    handleAddStockAndDaily(scanner);
                    break;
                case "2":
                    handleDeleteStockOrDaily(scanner);
                    break;
                case "3":
                    handleViewSpecificStock(scanner);
                    break;
                case "4":
                    handleUpdateStockInfo(scanner);
                    break;
                case "5":
                    stockDataManager.viewAllStocks();
                    break;
                case "6":
                    handleViewAllStocksLatest();
                    break;
                case "7":
                    handleViewAllStocksInterval(scanner);
                    break;
                case "8":
                    return;
                default:
                    System.out.println("Invalid choice, please try again.");
            }
        }
    }

    private static void handleAddStockAndDaily(Scanner scanner) {
        try {
            System.out.print("Enter stock symbol: ");
            String symbol = scanner.nextLine().trim();

            System.out.print("Enter company name: ");
            String companyName = scanner.nextLine().trim();

            System.out.print("Enter date (YYYY-MM-DD): ");
            String dateStr = scanner.nextLine().trim();
            Date date = Date.valueOf(dateStr);

            System.out.print("Open  price: ");
            double open = Double.parseDouble(scanner.nextLine().trim());
            System.out.print("High  price: ");
            double high = Double.parseDouble(scanner.nextLine().trim());
            System.out.print("Low   price: ");
            double low = Double.parseDouble(scanner.nextLine().trim());
            System.out.print("Close price: ");
            double close = Double.parseDouble(scanner.nextLine().trim());
            System.out.print("Volume: ");
            int volume = Integer.parseInt(scanner.nextLine().trim());

            stockDataManager.addStockAndDaily(symbol, companyName, date, open, high, low, close, volume);

        } catch (IllegalArgumentException e) {
            System.out.println("Invalid date or number format. Please check your input.");
        }
    }

    private static void handleDeleteStockOrDaily(Scanner scanner) {
        System.out.println("1. Delete ONE user daily row");
        System.out.println("2. Delete ENTIRE stock (and all its user-added daily rows)");
        System.out.print("Choose: ");
        String choice = scanner.nextLine().trim();

        switch (choice) {
            case "1":
                try {
                    System.out.print("Enter stock symbol: ");
                    String symbol = scanner.nextLine().trim();
                    System.out.print("Enter date (YYYY-MM-DD): ");
                    String dateStr = scanner.nextLine().trim();
                    Date date = Date.valueOf(dateStr);
                    stockDataManager.deleteUserDaily(symbol, date);
                } catch (IllegalArgumentException e) {
                    System.out.println("Invalid date format.");
                }
                break;
            case "2":
                System.out.print("Enter stock symbol to delete: ");
                String sym = scanner.nextLine().trim();
                stockDataManager.deleteStock(sym);
                break;
            default:
                System.out.println("Invalid choice.");
        }
    }

    private static void handleViewSpecificStock(Scanner scanner) {
        System.out.print("Enter stock symbol: ");
        String symbol = scanner.nextLine().trim();
        stockDataManager.viewStock(symbol);
    }

    private static void handleUpdateStockInfo(Scanner scanner) {
        System.out.println("Currently: only support updating company name.");
        System.out.print("Enter stock symbol: ");
        String symbol = scanner.nextLine().trim();
        System.out.print("Enter new company name: ");
        String newName = scanner.nextLine().trim();
        stockDataManager.updateCompanyName(symbol, newName);
    }

    private static void handleViewAllStocksLatest() {
        StockOverviewManager som = new StockOverviewManager();
        som.showLatestForAllSymbols();
    }

    private static void handleViewAllStocksInterval(Scanner scanner) {
        StockOverviewManager som = new StockOverviewManager();

        System.out.println("Select time interval for ALL symbols:");
        System.out.println("1. 1 week");
        System.out.println("2. 1 month");
        System.out.println("3. 1 year");
        System.out.println("4. 5 years");
        System.out.println("5. All available history");
        System.out.print("Choose [1-5]: ");

        int choice = readIntSafe(scanner);

        LocalDate end = LocalDate.now();
        LocalDate start;

        switch (choice) {
            case 1:
                start = end.minusWeeks(1);
                break;
            case 2:
                start = end.minusMonths(1);
                break;
            case 3:
                start = end.minusYears(1);
                break;
            case 4:
                start = end.minusYears(5);
                break;
            case 5:
                start = LocalDate.of(1900, 1, 1); // 很早的时间，相当于 all
                break;
            default:
                System.out.println("Invalid choice.");
                return;
        }

        som.showHistoryForAllSymbols(start, end);
    }


    // Friend Menu

    private static void runFriendsMenu(Scanner scanner, int userId) {
        while (true) {
            System.out.println();
            System.out.println("=== Friends Menu ===");
            System.out.println("1. View my friends");
            System.out.println("2. View my pending friend requests");
            System.out.println("3. Send a friend request");
            System.out.println("4. Respond to a friend request");
            System.out.println("5. Delete a friend");
            System.out.println("6. Back");
            System.out.print("Choose: ");

            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    friendManager.listFriends(userId);
                    break;
                case "2":
                    friendManager.listPendingRequests(userId);
                    break;
                case "3":
                    handleSendFriendRequest(scanner, userId);
                    break;
                case "4":
                    handleRespondFriendRequest(scanner, userId);
                    break;
                case "5":
                    handleDeleteFriend(scanner, userId);
                    break;
                case "6":
                    return;
                default:
                    System.out.println("Invalid choice, please try again.");
            }
        }
    }

    private static void handleSendFriendRequest(Scanner scanner, int userId) {
        System.out.print("Enter target username: ");
        String toUsername = scanner.nextLine().trim();
        friendManager.sendFriendRequest(userId, toUsername);
    }

    private static void handleRespondFriendRequest(Scanner scanner, int userId) {
        try {
            System.out.print("Enter request id (fr_id): ");
            int frId = Integer.parseInt(scanner.nextLine().trim());
            System.out.print("Accept or Reject? (A/R): ");
            String ans = scanner.nextLine().trim().toUpperCase();
            boolean accept;
            if ("A".equals(ans)) {
                accept = true;
            } else if ("R".equals(ans)) {
                accept = false;
            } else {
                System.out.println("Invalid choice, must be A or R.");
                return;
            }
            friendManager.respondToRequest(userId, frId, accept);
        } catch (NumberFormatException e) {
            System.out.println("Invalid fr_id.");
        }
    }



    //Show Historical Prices Menu
    private static void showHistoricalPrices(int userId) {
        Scanner sc = new Scanner(System.in);
        PortfolioManager pm = new PortfolioManager();
        StockHistoryManager shm = new StockHistoryManager();

        System.out.print("Enter portfolio id (pro_id): ");
        int proId = Integer.parseInt(sc.nextLine());

        List<String[]> holdings = pm.getHoldings(proId);
        if (holdings.isEmpty()) {
            System.out.println("No holdings in this portfolio.");
            return;
        }

        System.out.println("\n=== Current Holdings ===");
        int idx = 1;
        for (String[] h : holdings) {
            System.out.printf("%d) %s (shares=%s)\n", idx++, h[0], h[1]);
        }

        System.out.print("Select a stock by number: ");
        int choice = Integer.parseInt(sc.nextLine());
        if (choice < 1 || choice > holdings.size()) {
            System.out.println("Invalid choice.");
            return;
        }

        String symbol = holdings.get(choice - 1)[0];

        System.out.println("\nSelect time interval:");
        System.out.println("1. 1 week");
        System.out.println("2. 1 month");
        System.out.println("3. 3 months");
        System.out.println("4. 1 year");
        System.out.println("5. 5 years");
        System.out.println("6. All history");
        System.out.println("7. Custom interval");
        System.out.print("Choose [1-7]: ");

        int interval = Integer.parseInt(sc.nextLine());
        LocalDate end = LocalDate.now();
        LocalDate start;

        switch (interval) {
            case 1: start = end.minusWeeks(1); break;
            case 2: start = end.minusMonths(1); break;
            case 3: start = end.minusMonths(3); break;
            case 4: start = end.minusYears(1); break;
            case 5: start = end.minusYears(5); break;
            case 6: start = LocalDate.of(1900, 1, 1); break;
            case 7:
                System.out.print("Enter start date (YYYY-MM-DD): ");
                start = LocalDate.parse(sc.nextLine());
                System.out.print("Enter end date (YYYY-MM-DD): ");
                end = LocalDate.parse(sc.nextLine());
                break;
            default:
                System.out.println("Invalid choice.");
                return;
        }
        shm.printHistory(symbol, start, end);
    }

    private static void handleDeleteFriend(Scanner scanner, int userId) {
        System.out.println("Your current friends:");
        friendManager.listFriends(userId);

        try {
            System.out.print("Enter friend user_id to delete: ");
            int friendId = Integer.parseInt(scanner.nextLine().trim());
            if (friendId == userId) {
                System.out.println("You cannot delete yourself.");
                return;
            }
            friendManager.deleteFriend(userId, friendId);
        } catch (NumberFormatException e) {
            System.out.println("Invalid user_id.");
        }
    }



    // Portfolio Statistics Menu
    private static void handlePortfolioStatistics(java.util.Scanner scanner) {
        try {
            System.out.print("Enter portfolio id (pro_id): ");
            String line = scanner.nextLine().trim();
            int proId = Integer.parseInt(line);

            System.out.println();
            System.out.println("Select time interval:");
            System.out.println("1. 1 week");
            System.out.println("2. 1 month");
            System.out.println("3. 3 months");
            System.out.println("4. 1 year");
            System.out.println("5. 5 years");
            System.out.println("6. All available history");
            System.out.println("7. Custom date range");
            System.out.print("Choose [1-7]: ");

            String optStr = scanner.nextLine().trim();
            int opt = Integer.parseInt(optStr);

            java.time.LocalDate end = java.time.LocalDate.now();
            java.time.LocalDate start;

            switch (opt) {
                case 1:
                    start = end.minusWeeks(1);
                    break;
                case 2: 
                    start = end.minusMonths(1);
                    break;
                case 3: 
                    start = end.minusMonths(3);
                    break;
                case 4: 
                    start = end.minusYears(1);
                    break;
                case 5: 
                    start = end.minusYears(5);
                    break;
                case 6:
                    start = java.time.LocalDate.of(1900, 1, 1);
                    break;
                case 7:
                    System.out.print("Enter start date (YYYY-MM-DD): ");
                    String s = scanner.nextLine().trim();
                    System.out.print("Enter end date (YYYY-MM-DD): ");
                    String e = scanner.nextLine().trim();
                    start = java.time.LocalDate.parse(s);
                    end = java.time.LocalDate.parse(e);
                    break;
                default:
                    System.out.println("Invalid option, aborting statistics.");
                    return;
            }

            System.out.println();
            System.out.println("=== Portfolio Statistics ===");
            cs.toronto.edu.PortfolioStatsManager stats = new cs.toronto.edu.PortfolioStatsManager();

            stats.printStatsForPortfolio(proId, start, end);

            System.out.println();
            System.out.println("=== Covariance / Correlation Matrix ===");
            stats.printCovCorrMatrixForPortfolio(proId, start, end);

        } catch (NumberFormatException nfe) {
                System.out.println("Invalid number input. Please try again.");
        } catch (Exception ex) {
                System.out.println("Error while computing statistics: " + ex.getMessage());
                ex.printStackTrace();
        }
    }

    private static int readIntSafe(java.util.Scanner scanner) {
        while (true) {
            String line = scanner.nextLine().trim();
            if (line.isEmpty()) {
                System.out.print("Please enter a number: ");
                continue;
            }
            try {
                return Integer.parseInt(line);
            } catch (NumberFormatException e) {
                System.out.print("Invalid number, please enter an integer: ");
            }
        }
    }

    private static void runReviewMenuForList(java.util.Scanner sc, int currentUserId,
                                             int slId, ReviewManager reviewManager) {
        while (true) {
            System.out.println("=== Reviews Menu for Stock List " + slId + " ===");
            System.out.println("1. View reviews");
            System.out.println("2. Add / Edit my review");
            System.out.println("3. Delete a review");
            System.out.println("4. Back");
            System.out.print("Choose: ");

            int choice = readIntSafe(sc);

            if (choice == 4) {
                break;
            }

            switch (choice) {
                case 1:
                    reviewManager.showReviewsForList(slId, currentUserId);
                    break;

                case 2: {
                    System.out.println("Enter your review text (single line):");
                    String text = sc.nextLine();
                    reviewManager.upsertReview(slId, currentUserId, text);
                    break;
                }

                case 3: {
                    System.out.println("Delete options:");
                    System.out.println("1. Delete MY OWN review");
                    System.out.println("2. (If you are the list owner) delete someone else's review");
                    System.out.print("Choose: ");
                    int delOpt = readIntSafe(sc);

                    if (delOpt == 1) {
                        reviewManager.deleteReview(slId, currentUserId, currentUserId);
                    } else if (delOpt == 2) {
                        System.out.print("Enter user_id of the review to delete: ");
                        int targetUserId = readIntSafe(sc);
                        reviewManager.deleteReview(slId, currentUserId, targetUserId);
                    } else {
                        System.out.println("Invalid delete option.");
                    }
                    break;
                }

                default:
                    System.out.println("Invalid choice. Try again.");
            }
        }
    }


}