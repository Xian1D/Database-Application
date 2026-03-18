DROP TABLE IF EXISTS Transaction CASCADE;
DROP TABLE IF EXISTS Stock_added_by_user CASCADE;
DROP TABLE IF EXISTS Stock_daily CASCADE;
DROP TABLE IF EXISTS Stock_holdings CASCADE;
DROP TABLE IF EXISTS Review CASCADE;
DROP TABLE IF EXISTS Shared_list CASCADE;
DROP TABLE IF EXISTS List_Items CASCADE;
DROP TABLE IF EXISTS Stock_List CASCADE;
DROP TABLE IF EXISTS Friend_request CASCADE;
DROP TABLE IF EXISTS Friendship CASCADE;
DROP TABLE IF EXISTS Cash_account CASCADE;
DROP TABLE IF EXISTS Portfolios CASCADE;
DROP TABLE IF EXISTS Users CASCADE;
DROP TABLE IF EXISTS Stock CASCADE;


CREATE TABLE Users (
    user_id SERIAL PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    password VARCHAR(200) NOT NULL
);


CREATE TABLE Cash_account (
    ca_id SERIAL PRIMARY KEY,
    balance NUMERIC(15,2) DEFAULT 0
);


CREATE TABLE Portfolios (
    pro_id SERIAL PRIMARY KEY,
    user_id INT NOT NULL REFERENCES Users(user_id),
    pro_name VARCHAR(100),
    ca_id INT UNIQUE REFERENCES Cash_account(ca_id)
);


CREATE TABLE Friendship (
    fre_id SERIAL PRIMARY KEY,
    user1_id INT REFERENCES Users(user_id),
    user2_id INT REFERENCES Users(user_id),
    since_time TIMESTAMP,
    status VARCHAR(20),
    UNIQUE(user1_id, user2_id)
);


CREATE TABLE Friend_request (
    fr_id SERIAL PRIMARY KEY,
    from_user_id INT REFERENCES Users(user_id),
    to_user_id INT REFERENCES Users(user_id),
    status VARCHAR(20),
    request_time TIMESTAMP,
    UNIQUE(from_user_id, to_user_id)
);


CREATE TABLE Stock_List (
    sl_id SERIAL PRIMARY KEY,
    user_id INT REFERENCES Users(user_id),
    visibility VARCHAR(20),
    num_shared INT DEFAULT 0
);


CREATE TABLE List_Items (
    li_id SERIAL PRIMARY KEY,
    sl_id INT REFERENCES Stock_List(sl_id),
    symbol VARCHAR(5),
    UNIQUE(sl_id, symbol)
);


CREATE TABLE Shared_list (
    shl_id SERIAL PRIMARY KEY,
    sl_id INT REFERENCES Stock_List(sl_id),
    user_id INT REFERENCES Users(user_id),
    UNIQUE(sl_id, user_id)
);


CREATE TABLE Review (
    rev_id SERIAL PRIMARY KEY,
    sl_id INT REFERENCES Stock_List(sl_id),
    user_id INT REFERENCES Users(user_id),
    text TEXT,
    UNIQUE(sl_id, user_id)
);


CREATE TABLE Stock (
    symbol VARCHAR(8) PRIMARY KEY,
    company_name VARCHAR(200)
);


CREATE TABLE Stock_daily (
    time_stamp DATE,
    open REAL,
    high REAL,
    low REAL,
    close REAL,
    volume INT,
    symbol VARCHAR(5),
    PRIMARY KEY(symbol, time_stamp)
);


CREATE TABLE Stock_added_by_user (
    time_stamp DATE,
    open REAL,
    high REAL,
    low REAL,
    close REAL,
    volume INT,
    symbol VARCHAR(5),
    PRIMARY KEY(symbol, time_stamp)
);


CREATE TABLE Stock_holdings (
    sh_id SERIAL PRIMARY KEY,
    pro_id INT REFERENCES Portfolios(pro_id),
    symbol VARCHAR(5),
    shares INT NOT NULL DEFAULT 0,
    UNIQUE(pro_id, symbol)
);


CREATE TABLE Transaction (
    trans_id SERIAL PRIMARY KEY,
    pro_id INT REFERENCES Portfolios(pro_id),
    type VARCHAR(10),
    symbol VARCHAR(5),
    shares INT,
    price NUMERIC(15,4),
    time_stamp TIMESTAMP,
    cash_change NUMERIC(15,2)
);
