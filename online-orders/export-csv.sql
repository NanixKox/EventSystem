CALL CSVWRITE('tests/results/db/catalog_products.csv', 'SELECT * FROM catalog_products');
CALL CSVWRITE('tests/results/db/inventory.csv',        'SELECT * FROM inventory');
CALL CSVWRITE('tests/results/db/orders.csv',           'SELECT * FROM orders');
CALL CSVWRITE('tests/results/db/shipments.csv',        'SELECT * FROM shipments');
CALL CSVWRITE('tests/results/db/notifications.csv',    'SELECT * FROM notifications');