/**
 * Samyuktha Yoga Studio — Supabase to MySQL Migration & Export Utility
 * 
 * This script connects to your Supabase instance, fetches all the live records from 
 * all 8 tables, and exports them into an ALL-IN-ONE MySQL-compatible SQL Dump file (`samyuktha_mysql_dump.sql`).
 * 
 * Includes full table creation schemas (CREATE TABLE IF NOT EXISTS) and safe DELETE statements
 * (avoiding TRUNCATE errors in phpMyAdmin/MilesWeb).
 * 
 * Usage:
 *   node scripts/export-supabase-to-mysql.cjs
 */

const fs = require('fs');
const path = require('path');
const { createClient } = require('@supabase/supabase-js');

// Native .env file parser to avoid dependency on dotenv module
const envPath = path.join(__dirname, '../.env');
if (fs.existsSync(envPath)) {
  const envContent = fs.readFileSync(envPath, 'utf8');
  envContent.split('\n').forEach(line => {
    const match = line.match(/^\s*([\w.-]+)\s*=\s*(.*)?\s*$/);
    if (match) {
      const key = match[1];
      let value = match[2] || '';
      if (value.startsWith('"') && value.endsWith('"')) value = value.slice(1, -1);
      if (value.startsWith("'") && value.endsWith("'")) value = value.slice(1, -1);
      process.env[key] = value.trim();
    }
  });
}

// Supabase credentials
const SUPABASE_URL = process.env.VITE_SUPABASE_URL || 'https://qyrbldzajdniyndcahhp.supabase.co';
const SUPABASE_KEY = process.env.VITE_SUPABASE_ANON_KEY || '';

if (!SUPABASE_KEY) {
  console.error('\n❌ ERROR: Supabase API Key is missing.');
  console.log('Please ensure VITE_SUPABASE_ANON_KEY is set in your .env file.\n');
  process.exit(1);
}

const supabase = createClient(SUPABASE_URL, SUPABASE_KEY);

const TABLE_SCHEMAS = {
  leads: `CREATE TABLE IF NOT EXISTS \`leads\` (
    \`id\` BIGINT PRIMARY KEY,
    \`name\` TEXT,
    \`first_name\` TEXT,
    \`last_name\` TEXT,
    \`full_name\` TEXT,
    \`mobile\` VARCHAR(50) NOT NULL,
    \`phone\` VARCHAR(50),
    \`gender\` VARCHAR(50),
    \`age\` VARCHAR(50),
    \`body_weight\` VARCHAR(50),
    \`health_conditions\` TEXT,
    \`health_condition_0\` TEXT,
    \`health_condition_1\` TEXT,
    \`trial_time\` VARCHAR(100),
    \`preferred_slot\` VARCHAR(100),
    \`time_slot\` VARCHAR(100),
    \`yoga_experience\` TEXT,
    \`trial_date\` VARCHAR(100),
    \`has_yoga_mat\` VARCHAR(50),
    \`booking_id\` VARCHAR(100),
    \`pass_number\` VARCHAR(100),
    \`status\` VARCHAR(50) DEFAULT 'New',
    \`priority\` INT DEFAULT 0,
    \`notes\` JSON,
    \`data\` JSON,
    \`created_at\` TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;`,

  members: `CREATE TABLE IF NOT EXISTS \`members\` (
    \`id\` BIGINT PRIMARY KEY,
    \`name\` VARCHAR(255) NOT NULL,
    \`first_name\` VARCHAR(100),
    \`last_name\` VARCHAR(100),
    \`mobile\` VARCHAR(50),
    \`phone\` VARCHAR(50),
    \`gender\` VARCHAR(50),
    \`age\` VARCHAR(50),
    \`plan\` VARCHAR(255),
    \`start_date\` VARCHAR(100),
    \`expires\` VARCHAR(100),
    \`status\` VARCHAR(50) DEFAULT 'Active',
    \`body_weight\` VARCHAR(50),
    \`health_conditions\` TEXT,
    \`yoga_experience\` TEXT,
    \`preferred_slot\` VARCHAR(100),
    \`custom_message\` TEXT,
    \`photo\` TEXT,
    \`data\` JSON,
    \`created_at\` TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;`,

  attendance: `CREATE TABLE IF NOT EXISTS \`attendance\` (
    \`id\` BIGINT PRIMARY KEY,
    \`name\` VARCHAR(255) NOT NULL,
    \`date\` VARCHAR(100),
    \`time\` VARCHAR(100),
    \`type\` VARCHAR(50) DEFAULT 'Member',
    \`class_type\` VARCHAR(255),
    \`method\` VARCHAR(50) DEFAULT 'Manual',
    \`status\` VARCHAR(50) DEFAULT 'Present',
    \`photo\` TEXT,
    \`data\` JSON,
    \`created_at\` TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;`,

  packages: `CREATE TABLE IF NOT EXISTS \`packages\` (
    \`id\` BIGINT PRIMARY KEY,
    \`name\` VARCHAR(255) NOT NULL,
    \`price\` DECIMAL(10, 2),
    \`duration\` VARCHAR(100),
    \`classes\` VARCHAR(100),
    \`status\` VARCHAR(50) DEFAULT 'Active',
    \`features\` TEXT,
    \`description\` TEXT,
    \`data\` JSON,
    \`created_at\` TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;`,

  settings: `CREATE TABLE IF NOT EXISTS \`settings\` (
    \`id\` VARCHAR(100) PRIMARY KEY DEFAULT 'studio_settings',
    \`center_name\` VARCHAR(255),
    \`email\` VARCHAR(255),
    \`phone\` VARCHAR(50),
    \`address\` TEXT,
    \`timings\` VARCHAR(255),
    \`website\` VARCHAR(255),
    \`data\` JSON,
    \`updated_at\` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;`,

  classes: `CREATE TABLE IF NOT EXISTS \`classes\` (
    \`id\` BIGINT PRIMARY KEY,
    \`name\` VARCHAR(255) NOT NULL,
    \`instructor\` VARCHAR(255),
    \`time\` VARCHAR(100),
    \`duration\` VARCHAR(100),
    \`capacity\` INT,
    \`days\` VARCHAR(255),
    \`data\` JSON,
    \`created_at\` TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;`,

  class_schedules: `CREATE TABLE IF NOT EXISTS \`class_schedules\` (
    \`id\` BIGINT PRIMARY KEY,
    \`class_id\` BIGINT,
    \`date\` VARCHAR(100),
    \`time\` VARCHAR(100),
    \`instructor\` VARCHAR(255),
    \`data\` JSON,
    \`created_at\` TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;`,

  app_store: `CREATE TABLE IF NOT EXISTS \`app_store\` (
    \`key\` VARCHAR(255) PRIMARY KEY,
    \`data\` JSON NOT NULL,
    \`updated_at\` TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;`
};

const TABLES = [
  { name: 'leads', primaryKey: 'id', jsonFields: ['notes', 'data'] },
  { name: 'members', primaryKey: 'id', jsonFields: ['data'] },
  { name: 'attendance', primaryKey: 'id', jsonFields: ['data'] },
  { name: 'packages', primaryKey: 'id', jsonFields: ['data'] },
  { name: 'settings', primaryKey: 'id', jsonFields: ['data'] },
  { name: 'classes', primaryKey: 'id', jsonFields: ['data'] },
  { name: 'class_schedules', primaryKey: 'id', jsonFields: ['data'] },
  { name: 'app_store', primaryKey: 'key', jsonFields: ['data'] }
];

// Helper to escape SQL values safely for MySQL
function escapeMySQLValue(val, isJson = false) {
  if (val === null || val === undefined) {
    return 'NULL';
  }
  if (typeof val === 'boolean') {
    return val ? '1' : '0';
  }
  if (typeof val === 'number') {
    return String(val);
  }
  if (typeof val === 'object' || isJson) {
    const jsonStr = typeof val === 'object' ? JSON.stringify(val) : String(val);
    return `'${jsonStr.replace(/\\/g, '\\\\').replace(/'/g, "\\'")}'`;
  }
  
  // Escape strings
  const escaped = String(val)
    .replace(/\\/g, '\\\\')
    .replace(/'/g, "\\'")
    .replace(/\r/g, '\\r')
    .replace(/\n/g, '\\n');
  return `'${escaped}'`;
}

async function runMigration() {
  console.log('============================================================');
  console.log('🧘 SAMYUKTHA YOGA — ALL-IN-ONE SUPABASE TO MYSQL EXPORT TOOL');
  console.log('============================================================');
  console.log(`Connecting to Supabase at: ${SUPABASE_URL}`);
  
  const timestamp = new Date().toISOString().replace(/T/, ' ').replace(/\..+/, '');
  let sqlDump = `-- ============================================================================\n`;
  sqlDump += `-- Samyuktha Yoga Studio — Live MySQL Self-Contained Data Dump\n`;
  sqlDump += `-- Generated: ${timestamp}\n`;
  sqlDump += `-- Compatible with: MilesWeb / phpMyAdmin (MySQL 5.7+ / MariaDB 10.2+)\n`;
  sqlDump += `-- ============================================================================\n\n`;
  
  // Disable foreign key checks for clean insertions
  sqlDump += `SET FOREIGN_KEY_CHECKS = 0;\n`;
  sqlDump += `SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";\n`;
  sqlDump += `START TRANSACTION;\n`;
  sqlDump += `SET time_zone = "+00:00";\n\n`;

  for (const table of TABLES) {
    console.log(`\n📦 Processing table: "${table.name}"...`);
    
    // Add CREATE TABLE IF NOT EXISTS
    sqlDump += `-- ----------------------------------------------------------------------------\n`;
    sqlDump += `-- Table structure & data for \`${table.name}\`\n`;
    sqlDump += `-- ----------------------------------------------------------------------------\n`;
    if (TABLE_SCHEMAS[table.name]) {
      sqlDump += `${TABLE_SCHEMAS[table.name]}\n\n`;
    }
    
    // Safe clean using DELETE FROM (never fails, doesn't require DROP privileges)
    sqlDump += `DELETE FROM \`${table.name}\`;\n\n`;

    try {
      const { data, error } = await supabase
        .from(table.name)
        .select('*');
        
      if (error) {
        throw error;
      }
      
      if (!data || data.length === 0) {
        console.log(`   ℹ️ Table "${table.name}" created (0 rows in source).`);
        continue;
      }

      console.log(`   ✅ Retrieved ${data.length} records from "${table.name}".`);
      
      // Get columns list from first item
      const columns = Object.keys(data[0]);
      
      // Form insert statement header
      sqlDump += `INSERT INTO \`${table.name}\` (\`${columns.join('`, `')}\`) VALUES\n`;
      
      const insertRows = data.map((row, index) => {
        const valuesList = columns.map(col => {
          const isJson = table.jsonFields.includes(col);
          return escapeMySQLValue(row[col], isJson);
        });
        
        const isLast = index === data.length - 1;
        return `(${valuesList.join(', ')})${isLast ? ';' : ','}`;
      });
      
      sqlDump += insertRows.join('\n') + `\n\n`;
      
    } catch (err) {
      console.error(`   ❌ ERROR: Failed to fetch from "${table.name}":`, err.message);
    }
  }

  // Re-enable foreign key checks and commit transaction
  sqlDump += `COMMIT;\n`;
  sqlDump += `SET FOREIGN_KEY_CHECKS = 1;\n`;

  const outputPath = path.join(__dirname, '../samyuktha_mysql_dump.sql');
  fs.writeFileSync(outputPath, sqlDump, 'utf8');
  
  console.log('\n============================================================');
  console.log('🎉 ALL-IN-ONE EXPORT COMPLETE!');
  console.log('============================================================');
  console.log(`Saved output SQL Dump to:`);
  console.log(`👉 ${path.resolve(outputPath)}`);
  console.log('\nInstructions for MilesWeb phpMyAdmin:');
  console.log('1. Open your MilesWeb phpMyAdmin.');
  console.log('2. Click on your database on the left.');
  console.log('3. Click the "Import" tab at the top.');
  console.log('4. Choose "samyuktha_mysql_dump.sql" and click "Go"!');
  console.log('============================================================\n');
}

runMigration();
