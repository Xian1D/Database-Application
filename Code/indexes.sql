-- Part 1. Portfolios & Cash & Holdings
CREATE INDEX IF NOT EXISTS idx_portfolios_user_id
    ON Portfolios(user_id);

CREATE INDEX IF NOT EXISTS idx_cash_account_owner
    ON Cash_account(owner);

CREATE INDEX IF NOT EXISTS idx_stock_holdings_pro_id
    ON Stock_holdings(pro_id);

CREATE INDEX IF NOT EXISTS idx_stock_holdings_symbol
    ON Stock_holdings(symbol);

CREATE INDEX IF NOT EXISTS idx_transaction_pro_id_time
    ON Transaction(pro_id, time_stamp);


-- Part 2. Stock price history
CREATE INDEX IF NOT EXISTS idx_stock_daily_symbol_date
    ON Stock_daily(symbol, time_stamp);

CREATE INDEX IF NOT EXISTS idx_stock_added_symbol_date
    ON Stock_added_by_user(symbol, time_stamp);


-- Part 3. Friends & Friend Requests
CREATE INDEX IF NOT EXISTS idx_friendship_user1
    ON Friendship(user1_id);

CREATE INDEX IF NOT EXISTS idx_friendship_user2
    ON Friendship(user2_id);

CREATE INDEX IF NOT EXISTS idx_friend_request_to_status
    ON Friend_request(to_user_id, status);

CREATE INDEX IF NOT EXISTS idx_friend_request_from_to_time
    ON Friend_request(from_user_id, to_user_id, request_time);


-- Part 4. Stock Lists & Sharing
CREATE INDEX IF NOT EXISTS idx_stock_list_owner
    ON Stock_List(user_id);

CREATE INDEX IF NOT EXISTS idx_stock_list_visibility
    ON Stock_List(visibility);

CREATE INDEX IF NOT EXISTS idx_list_items_sl
    ON List_Items(sl_id);

CREATE INDEX IF NOT EXISTS idx_shared_list_sl
    ON Shared_list(sl_id);

CREATE INDEX IF NOT EXISTS idx_shared_list_user
    ON Shared_list(user_id);


-- Part 5. Reviews
CREATE INDEX IF NOT EXISTS idx_review_sl
    ON Review(sl_id);
    
CREATE INDEX IF NOT EXISTS idx_review_user
    ON Review(user_id);
