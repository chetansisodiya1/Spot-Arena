SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `activity_feed` (
  `created_at` datetime(6) NOT NULL,
  `id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `user_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `type` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `visibility` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `data` json NOT NULL,
  PRIMARY KEY (`id`),
  KEY `activity_created_idx` (`created_at`),
  KEY `FKt4b7nk6xcwhq07id938sysuom` (`user_id`),
  CONSTRAINT `FKt4b7nk6xcwhq07id938sysuom` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `assets` (
  `decimals` int NOT NULL,
  `is_active` bit(1) NOT NULL,
  `is_tradeable` bit(1) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `binance_symbol` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `category` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `coin_gecko_id` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `icon_url` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `name` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `symbol` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `assets_symbol_idx` (`symbol`),
  UNIQUE KEY `assets_binance_symbol_idx` (`binance_symbol`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `badges` (
  `id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `code` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `icon` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `name` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `badges_code_idx` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `candles` (
  `close` decimal(38,18) NOT NULL,
  `high` decimal(38,18) NOT NULL,
  `low` decimal(38,18) NOT NULL,
  `open` decimal(38,18) NOT NULL,
  `volume` decimal(38,18) NOT NULL,
  `open_time` datetime(6) NOT NULL,
  `asset_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `interval` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `source` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`open_time`,`asset_id`,`interval`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `copy_relationships` (
  `allocation` decimal(20,2) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `stopped_at` datetime(6) DEFAULT NULL,
  `follower_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `leader_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `copy_pair_idx` (`follower_id`,`leader_id`),
  KEY `FKaa65f5ytksd3qmoy5ddcchalu` (`leader_id`),
  CONSTRAINT `FK5tht3wvympmpkf1x2768cndj1` FOREIGN KEY (`follower_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKaa65f5ytksd3qmoy5ddcchalu` FOREIGN KEY (`leader_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `daily_stats` (
  `daily_pnl` decimal(38,18) NOT NULL,
  `date` date NOT NULL,
  `ending_equity` decimal(38,18) NOT NULL,
  `fees_paid` decimal(38,18) NOT NULL,
  `losses` int NOT NULL,
  `starting_equity` decimal(38,18) NOT NULL,
  `trades_count` int NOT NULL,
  `volume` decimal(38,18) NOT NULL,
  `wins` int NOT NULL,
  `user_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`date`,`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `dca_plans` (
  `day_of_week` int DEFAULT NULL,
  `fiat_amount` decimal(20,2) NOT NULL,
  `cancelled_at` datetime(6) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `next_run_at` datetime(6) NOT NULL,
  `asset_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `strategy_tag_id` char(36) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `user_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `interval` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKlfo31gxptqy4sbqq8nuhxni06` (`asset_id`),
  KEY `FKm44r669joxr5qgta2jwmem08t` (`strategy_tag_id`),
  KEY `FKsv98ihkmb1qots5j7obxvk7kw` (`user_id`),
  CONSTRAINT `FKlfo31gxptqy4sbqq8nuhxni06` FOREIGN KEY (`asset_id`) REFERENCES `assets` (`id`),
  CONSTRAINT `FKm44r669joxr5qgta2jwmem08t` FOREIGN KEY (`strategy_tag_id`) REFERENCES `strategy_tags` (`id`),
  CONSTRAINT `FKsv98ihkmb1qots5j7obxvk7kw` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `dca_runs` (
  `price` decimal(38,18) DEFAULT NULL,
  `quantity` decimal(38,18) DEFAULT NULL,
  `executed_at` datetime(6) NOT NULL,
  `id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `order_id` char(36) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `plan_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `user_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `error` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `status` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKf5xnvdobk9raua0bhpywo4864` (`plan_id`),
  KEY `FKt9txf1l4k8p9uqatvl9u7ueu9` (`user_id`),
  CONSTRAINT `FKf5xnvdobk9raua0bhpywo4864` FOREIGN KEY (`plan_id`) REFERENCES `dca_plans` (`id`),
  CONSTRAINT `FKt9txf1l4k8p9uqatvl9u7ueu9` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `equity_snapshots` (
  `cash` decimal(38,18) NOT NULL,
  `holdings_value` decimal(38,18) NOT NULL,
  `margin_locked` decimal(38,18) NOT NULL,
  `realized_pnl` decimal(38,18) NOT NULL,
  `total_equity` decimal(38,18) NOT NULL,
  `unrealized_pnl` decimal(38,18) NOT NULL,
  `captured_at` datetime(6) NOT NULL,
  `id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `user_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  KEY `equity_user_time_idx` (`user_id`,`captured_at`),
  CONSTRAINT `FKjbsede57rtjqeip7we8mkeho1` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `fills` (
  `fee` decimal(38,18) NOT NULL,
  `is_maker` bit(1) NOT NULL,
  `notional` decimal(38,18) NOT NULL,
  `price` decimal(38,18) NOT NULL,
  `quantity` decimal(38,18) NOT NULL,
  `realized_pnl` decimal(38,18) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `asset_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `fee_asset_id` char(36) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `order_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `position_id` char(36) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `user_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `direction` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `side` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  KEY `fills_user_created_idx` (`user_id`,`created_at`),
  KEY `FK8p5f588wbqma1u4kc6oh034nh` (`asset_id`),
  KEY `FKkcn9uygf2eor7knfhltoy5o4o` (`fee_asset_id`),
  KEY `FKfyemt7d7mx04liadgmkga34cl` (`order_id`),
  KEY `FKrmxnvj0f6sobp17rxqgy67j8p` (`position_id`),
  CONSTRAINT `FK8p5f588wbqma1u4kc6oh034nh` FOREIGN KEY (`asset_id`) REFERENCES `assets` (`id`),
  CONSTRAINT `FKfyemt7d7mx04liadgmkga34cl` FOREIGN KEY (`order_id`) REFERENCES `orders` (`id`),
  CONSTRAINT `FKkcn9uygf2eor7knfhltoy5o4o` FOREIGN KEY (`fee_asset_id`) REFERENCES `assets` (`id`),
  CONSTRAINT `FKqph59y5y72i46etjsglpn4ope` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKrmxnvj0f6sobp17rxqgy67j8p` FOREIGN KEY (`position_id`) REFERENCES `positions` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `friendships` (
  `accepted_at` datetime(6) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `addressee_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `requester_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `friendships_pair_idx` (`requester_id`,`addressee_id`),
  KEY `FKeq5r8dvxs43wkt7or9pdno9av` (`addressee_id`),
  CONSTRAINT `FKas6bp8so5n3pfcqtfxt72e1ii` FOREIGN KEY (`requester_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKeq5r8dvxs43wkt7or9pdno9av` FOREIGN KEY (`addressee_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `grid_bots` (
  `amount_per_grid` decimal(38,18) NOT NULL,
  `grid_count` int NOT NULL,
  `lower_price` decimal(38,18) NOT NULL,
  `realized_pnl` decimal(38,18) NOT NULL,
  `upper_price` decimal(38,18) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `stopped_at` datetime(6) DEFAULT NULL,
  `asset_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `user_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  KEY `grid_user_status_idx` (`user_id`,`status`),
  KEY `FK7g66tr28ncas7u461ym2so9aw` (`asset_id`),
  CONSTRAINT `FK7g66tr28ncas7u461ym2so9aw` FOREIGN KEY (`asset_id`) REFERENCES `assets` (`id`),
  CONSTRAINT `FKjr5nggwsgqa6vichlrh2c4yhh` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `grid_orders` (
  `level` int NOT NULL,
  `price` decimal(38,18) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `bot_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `order_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `side` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  KEY `grid_bot_status_idx` (`bot_id`,`status`),
  CONSTRAINT `FKehpj9lqj7i4utwv6ftyyr3o0c` FOREIGN KEY (`bot_id`) REFERENCES `grid_bots` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `internal_transfers` (
  `fee` decimal(38,18) NOT NULL,
  `quantity` decimal(38,18) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `asset_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `recipient_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `sender_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `note` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `status` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  KEY `transfers_sender_created_idx` (`sender_id`,`created_at`),
  KEY `FKjedtqqcrndbj7e8yde3g7q4ya` (`asset_id`),
  KEY `FKbt07wcxms6ommroa80pgewj5c` (`recipient_id`),
  CONSTRAINT `FK6j0g8o1nhrwfocjsslxhiqtaa` FOREIGN KEY (`sender_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKbt07wcxms6ommroa80pgewj5c` FOREIGN KEY (`recipient_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKjedtqqcrndbj7e8yde3g7q4ya` FOREIGN KEY (`asset_id`) REFERENCES `assets` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `leaderboard_entries` (
  `equity` decimal(38,18) NOT NULL,
  `pnl_pct` decimal(20,8) NOT NULL,
  `rank` int NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `user_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `period` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `season` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  KEY `leaderboard_period_rank_idx` (`period`,`rank`),
  KEY `FK1xp9a2rpkpolc9rfh9sndp0d3` (`user_id`),
  CONSTRAINT `FK1xp9a2rpkpolc9rfh9sndp0d3` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `ledger_entries` (
  `amount` decimal(38,18) NOT NULL,
  `balance_after` decimal(38,18) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `asset_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `user_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `wallet_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `memo` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `reference_id` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `reference_type` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `type` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  KEY `ledger_user_created_idx` (`user_id`,`created_at`),
  KEY `FKkmx6399anq6ekijan471vh5yf` (`asset_id`),
  KEY `FKcfwn04lfp5eyco3vbjc3729ib` (`wallet_id`),
  CONSTRAINT `FK6vw5a0k43cjuxvn3t60dfxnf7` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKcfwn04lfp5eyco3vbjc3729ib` FOREIGN KEY (`wallet_id`) REFERENCES `wallets` (`id`),
  CONSTRAINT `FKkmx6399anq6ekijan471vh5yf` FOREIGN KEY (`asset_id`) REFERENCES `assets` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `liquidations` (
  `collateral_lost` decimal(38,18) NOT NULL,
  `fee` decimal(38,18) NOT NULL,
  `loss` decimal(38,18) NOT NULL,
  `trigger_price` decimal(38,18) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `position_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `user_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  KEY `FKgt247jq3hd7h72k4vcuoefgx3` (`position_id`),
  KEY `FK3mddi44ltro3sb88gjm86vnvs` (`user_id`),
  CONSTRAINT `FK3mddi44ltro3sb88gjm86vnvs` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKgt247jq3hd7h72k4vcuoefgx3` FOREIGN KEY (`position_id`) REFERENCES `positions` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `market_stats` (
  `ask` decimal(38,18) NOT NULL,
  `bid` decimal(38,18) NOT NULL,
  `change24h_pct` decimal(20,8) NOT NULL,
  `high24h` decimal(38,18) NOT NULL,
  `low24h` decimal(38,18) NOT NULL,
  `price` decimal(38,18) NOT NULL,
  `volume24h_quote` decimal(38,18) NOT NULL,
  `last_tick_at` datetime(6) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `asset_id` varchar(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `source` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`asset_id`),
  CONSTRAINT `FK6l4d6e1wr0oxvte5ypcx99217` FOREIGN KEY (`asset_id`) REFERENCES `assets` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `notifications` (
  `created_at` datetime(6) NOT NULL,
  `read_at` datetime(6) DEFAULT NULL,
  `id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `user_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `body` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `title` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `type` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `data` json NOT NULL,
  PRIMARY KEY (`id`),
  KEY `notifications_user_created_idx` (`user_id`,`created_at`),
  CONSTRAINT `FK9y21adhxn0ayjhfocscqox7bh` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `orders` (
  `average_fill_price` decimal(38,18) DEFAULT NULL,
  `collateral` decimal(38,18) NOT NULL,
  `fee_paid` decimal(38,18) NOT NULL,
  `filled_quantity` decimal(38,18) NOT NULL,
  `leverage` decimal(8,2) NOT NULL,
  `limit_price` decimal(38,18) DEFAULT NULL,
  `quantity` decimal(38,18) NOT NULL,
  `stop_loss_price` decimal(38,18) DEFAULT NULL,
  `stop_price` decimal(38,18) DEFAULT NULL,
  `take_profit_price` decimal(38,18) DEFAULT NULL,
  `trail_percent` decimal(10,6) DEFAULT NULL,
  `trail_price` decimal(38,18) DEFAULT NULL,
  `trigger_price` decimal(38,18) DEFAULT NULL,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `asset_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `parent_order_id` char(36) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `strategy_tag_id` char(36) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `user_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `direction` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `idempotency_key` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `margin_type` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `market_type` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `side` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `time_in_force` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `type` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `orders_idempotency_idx` (`user_id`,`idempotency_key`),
  KEY `orders_user_created_idx` (`user_id`,`created_at`),
  KEY `orders_open_id_idx` (`status`,`id`),
  KEY `FK4fsqxj3sl5bx8yacx0lt3u8a9` (`asset_id`),
  KEY `FKcpx5vabqyff74ds6xhvoewojd` (`strategy_tag_id`),
  CONSTRAINT `FK32ql8ubntj5uh44ph9659tiih` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FK4fsqxj3sl5bx8yacx0lt3u8a9` FOREIGN KEY (`asset_id`) REFERENCES `assets` (`id`),
  CONSTRAINT `FKcpx5vabqyff74ds6xhvoewojd` FOREIGN KEY (`strategy_tag_id`) REFERENCES `strategy_tags` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `payment_events` (
  `processed_at` datetime(6) DEFAULT NULL,
  `received_at` datetime(6) NOT NULL,
  `id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `event_id` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `event_type` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `gateway` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `payload` json NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `payment_event_gateway_id_idx` (`gateway`,`event_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `payment_orders` (
  `crypto_quantity` decimal(38,18) NOT NULL,
  `fiat_amount` decimal(20,2) NOT NULL,
  `price_at_purchase` decimal(38,18) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `paid_at` datetime(6) DEFAULT NULL,
  `crypto_asset_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `user_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `checkout_url` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `fiat_currency` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `gateway` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `gateway_order_id` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `idempotency_key` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `payment_gateway_order_idx` (`gateway`,`gateway_order_id`),
  UNIQUE KEY `payment_idempotency_idx` (`user_id`,`idempotency_key`),
  KEY `FK1xqflr2augwnatadldh6e14gs` (`crypto_asset_id`),
  CONSTRAINT `FK1xqflr2augwnatadldh6e14gs` FOREIGN KEY (`crypto_asset_id`) REFERENCES `assets` (`id`),
  CONSTRAINT `FKhu5t5owt2qq73w97i7y43s2gg` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `positions` (
  `average_entry_price` decimal(38,18) NOT NULL,
  `close_price` decimal(38,18) DEFAULT NULL,
  `collateral` decimal(38,18) NOT NULL,
  `funding_rate` decimal(20,10) NOT NULL,
  `leverage` decimal(8,2) NOT NULL,
  `liquidation_price` decimal(38,18) DEFAULT NULL,
  `quantity` decimal(38,18) NOT NULL,
  `stop_loss_price` decimal(38,18) DEFAULT NULL,
  `take_profit_price` decimal(38,18) DEFAULT NULL,
  `closed_at` datetime(6) DEFAULT NULL,
  `last_funding_at` datetime(6) DEFAULT NULL,
  `opened_at` datetime(6) NOT NULL,
  `asset_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `strategy_tag_id` char(36) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `user_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `close_reason` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `direction` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `margin_type` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `market_type` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  KEY `positions_user_status_idx` (`user_id`,`status`),
  KEY `positions_open_id_idx` (`status`,`id`),
  KEY `FKjwc3vnrhn4it3aa6l24wga0` (`asset_id`),
  KEY `FKlsmj8wur06593g3rui7rufus7` (`strategy_tag_id`),
  CONSTRAINT `FK6330vxpwpi2c9ow76w5yarx9x` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKjwc3vnrhn4it3aa6l24wga0` FOREIGN KEY (`asset_id`) REFERENCES `assets` (`id`),
  CONSTRAINT `FKlsmj8wur06593g3rui7rufus7` FOREIGN KEY (`strategy_tag_id`) REFERENCES `strategy_tags` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `price_alerts` (
  `reference_price` decimal(38,18) DEFAULT NULL,
  `target_value` decimal(38,18) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `triggered_at` datetime(6) DEFAULT NULL,
  `asset_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `user_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `condition` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  KEY `alerts_user_status_idx` (`user_id`,`status`),
  KEY `alerts_active_idx` (`status`,`id`),
  KEY `FK79ctsk5gvrfm1qprhij0a0hh0` (`asset_id`),
  CONSTRAINT `FK79ctsk5gvrfm1qprhij0a0hh0` FOREIGN KEY (`asset_id`) REFERENCES `assets` (`id`),
  CONSTRAINT `FKaqq01qkath6ujf2ikwey10q8l` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `quest_claims` (
  `reward` decimal(38,18) NOT NULL,
  `reward_quantity` decimal(38,18) DEFAULT NULL,
  `claimed_at` datetime(6) NOT NULL,
  `id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `user_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `day` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `quest_id` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `reward_symbol` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `quest_claims_user_quest_day_idx` (`user_id`,`quest_id`,`day`),
  CONSTRAINT `FKfwb0bva5n1igw5rk33dnyfxh5` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `staking_positions` (
  `accrued` decimal(38,18) NOT NULL,
  `amount` decimal(38,18) NOT NULL,
  `apr` decimal(10,6) NOT NULL,
  `last_accrued_at` datetime(6) NOT NULL,
  `started_at` datetime(6) NOT NULL,
  `unstaked_at` datetime(6) DEFAULT NULL,
  `asset_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `user_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  KEY `staking_user_status_idx` (`user_id`,`status`),
  KEY `staking_status_idx` (`status`),
  KEY `FKkiym4kdu77pt7cot08rbq9kaf` (`asset_id`),
  CONSTRAINT `FK9hagk61reu5s7mgx93lwmeh98` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKkiym4kdu77pt7cot08rbq9kaf` FOREIGN KEY (`asset_id`) REFERENCES `assets` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `strategy_tags` (
  `created_at` datetime(6) NOT NULL,
  `id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `user_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `color` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `name` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `strategy_tags_user_name_idx` (`user_id`,`name`),
  CONSTRAINT `FK6lch82ptiajasg2qvqb4g2t9u` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `streak_activities` (
  `date` date NOT NULL,
  `points` int NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `user_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `activity_type` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `streak_activity_user_day_type_idx` (`user_id`,`date`,`activity_type`),
  CONSTRAINT `FKrdmlh0uq1nah2lo9jxs0j25y4` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `streak_rewards` (
  `amount` decimal(20,2) NOT NULL,
  `days_required` int NOT NULL,
  `id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `description` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `reward_type` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `streak_rewards_days_required_idx` (`days_required`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `streaks` (
  `current_days` int NOT NULL,
  `freezes_remaining` int NOT NULL,
  `last_activity_date` date DEFAULT NULL,
  `longest_days` int NOT NULL,
  `points` int NOT NULL,
  `total_active_days` int NOT NULL,
  `streak_started_at` datetime(6) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `user_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_badges` (
  `earned_at` datetime(6) NOT NULL,
  `badge_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `user_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`badge_id`,`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_settings` (
  `default_leverage` decimal(8,2) NOT NULL,
  `user_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `base_currency` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `fee_tier` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `streak_timezone` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `theme` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `notification_prefs` json NOT NULL,
  PRIMARY KEY (`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `user_streak_rewards` (
  `claimed_at` datetime(6) NOT NULL,
  `reward_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `user_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`reward_id`,`user_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `users` (
  `created_at` datetime(6) NOT NULL,
  `deleted_at` datetime(6) DEFAULT NULL,
  `email_verified_at` datetime(6) DEFAULT NULL,
  `last_login_at` datetime(6) DEFAULT NULL,
  `updated_at` datetime(6) NOT NULL,
  `username_confirmed_at` datetime(6) DEFAULT NULL,
  `id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `auth_subject` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `avatar_url` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `bio` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `country` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `display_name` varchar(255) COLLATE utf8mb4_unicode_ci DEFAULT NULL,
  `email` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `profile_visibility` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `status` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `timezone` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  `username` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `users_auth_subject_idx` (`auth_subject`),
  UNIQUE KEY `users_email_idx` (`email`),
  UNIQUE KEY `users_username_idx` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `wallets` (
  `balance` decimal(38,18) NOT NULL,
  `locked_balance` decimal(38,18) NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `updated_at` datetime(6) NOT NULL,
  `asset_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `user_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `type` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `wallets_user_asset_type_idx` (`user_id`,`asset_id`,`type`),
  KEY `FKpdmq0tmla64dwwepuymksbwyl` (`asset_id`),
  CONSTRAINT `FKc1foyisidw7wqqrkamafuwn4e` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`),
  CONSTRAINT `FKpdmq0tmla64dwwepuymksbwyl` FOREIGN KEY (`asset_id`) REFERENCES `assets` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;
/*!40101 SET @saved_cs_client     = @@character_set_client */;
/*!50503 SET character_set_client = utf8mb4 */;
CREATE TABLE `watchlist_items` (
  `sort_order` int NOT NULL,
  `created_at` datetime(6) NOT NULL,
  `id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `user_id` char(36) COLLATE utf8mb4_unicode_ci NOT NULL,
  `symbol` varchar(255) COLLATE utf8mb4_unicode_ci NOT NULL,
  PRIMARY KEY (`id`),
  UNIQUE KEY `watchlist_user_symbol_idx` (`user_id`,`symbol`),
  CONSTRAINT `FK3hh4g1xnal6keiwwf72epes0e` FOREIGN KEY (`user_id`) REFERENCES `users` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
/*!40101 SET character_set_client = @saved_cs_client */;

SET FOREIGN_KEY_CHECKS = 1;
