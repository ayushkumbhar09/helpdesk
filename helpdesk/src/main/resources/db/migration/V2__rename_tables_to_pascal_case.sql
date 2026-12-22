-- Table names use PascalCase with no underscores. Column names are unchanged.
-- MySQL on Windows treats "users" and "Users" as the same name, so those tables
-- go through a temporary name first. Each rename is its own statement because
-- MySQL-compatible databases such as TiDB do not chain renames reliably.
RENAME TABLE users TO UsersTemp;
RENAME TABLE UsersTemp TO Users;

RENAME TABLE categories TO CategoriesTemp;
RENAME TABLE CategoriesTemp TO Categories;

RENAME TABLE tickets TO TicketsTemp;
RENAME TABLE TicketsTemp TO Tickets;

RENAME TABLE ticket_comments TO TicketComments;
RENAME TABLE ticket_status_history TO TicketStatusHistory;
RENAME TABLE ai_suggestions TO AiSuggestions;
