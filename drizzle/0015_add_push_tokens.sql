CREATE TABLE `push_tokens` (
	`token` varchar(255) NOT NULL,
	`platform` enum('android','ios') NOT NULL,
	`createdAt` timestamp NOT NULL DEFAULT (now()),
	`updatedAt` timestamp NOT NULL DEFAULT (now()) ON UPDATE CURRENT_TIMESTAMP,
	CONSTRAINT `push_tokens_token_pk` PRIMARY KEY(`token`)
);
