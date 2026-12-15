-- Problem: Find names containing a literal term, ignoring case.
-- Query: Bind ? to the term after escaping ! as !!, % as !%, and _ as !_.
SELECT id, name, price
FROM products
WHERE LOWER(name) LIKE CONCAT('%', LOWER(?), '%') ESCAPE '!'
ORDER BY name ASC, id ASC;

-- Explanation: The escape character preserves literal LIKE metacharacters.
-- Expected output example for the term "laptop":
-- id | name         | price
--  1 | Laptop Basic | 500.00
--  2 | Laptop Pro   | 999.00

-- Problem: Return a page of products within an inclusive price range.
-- Query: Bind ? to minimum price, maximum price, page size, then offset.
SELECT id, name, price
FROM products
WHERE price >= ? AND price <= ?
ORDER BY price ASC, id ASC
LIMIT ? OFFSET ?;

-- Explanation: ID breaks price ties; offset is page number multiplied by page size.
-- Expected output example:
-- id | name         | price
--  1 | Laptop Basic | 500.00
--  3 | Phone        | 750.00
