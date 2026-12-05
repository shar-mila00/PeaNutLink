
<?php

header("Content-Type: application/json; charset=UTF-8");

require_once __DIR__ . "/config/database.php";

echo json_encode([
    "success" => true,
    "message" => "Peanut Supply Chain API is running",
    "database" => "Connected",
    "version" => "1.0"
]);
