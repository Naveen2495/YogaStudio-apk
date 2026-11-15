const fs = require('fs');
const { execSync } = require('child_process');

// 1. Get raw previous SQL dump from git
const rawSql = execSync('git show 00b54ac:samyuktha_mysql_dump.sql', { maxBuffer: 50 * 1024 * 1024 }).toString('utf8');

// 2. Read table schemas from mysql-migration.sql
const migrationSql = fs.readFileSync('mysql-migration.sql', 'utf8');

const tableNames = ['leads', 'members', 'attendance', 'packages', 'settings', 'classes', 'class_schedules', 'app_store'];
const schemas = {};

tableNames.forEach(t => {
  const regex = new RegExp(`CREATE TABLE IF NOT EXISTS (?:\\\`?${t}\\\`?|${t})\\s*\\([\\s\\S]*?\\)\\s*ENGINE=[^;]+;`, 'i');
  const match = migrationSql.match(regex);
  if (match) {
    schemas[t] = match[0];
  } else {
    console.warn('Could not find schema for', t);
  }
});

let newSql = `-- ============================================================================
-- Samyuktha Yoga Studio — Live MySQL Self-Contained Data Dump
-- All-in-One: Includes Table Creation (CREATE TABLE IF NOT EXISTS) + All Live Data
-- Compatible with: MilesWeb / phpMyAdmin (MySQL 5.7+ / MariaDB 10.2+)
-- ============================================================================

SET FOREIGN_KEY_CHECKS = 0;
SET SQL_MODE = "NO_AUTO_VALUE_ON_ZERO";
SET NAMES utf8mb4;
START TRANSACTION;

`;

// Helper to extract the INSERT block for a specific table
function getInsertBlock(table, sql) {
  const startMarker = `INSERT INTO \`${table}\``;
  const startIndex = sql.indexOf(startMarker);
  if (startIndex === -1) return null;
  
  // Find the ending semicolon
  let inString = false;
  let escape = false;
  let quoteChar = null;
  
  for (let i = startIndex; i < sql.length; i++) {
    const c = sql[i];
    if (escape) {
      escape = false;
      continue;
    }
    if (c === '\\') {
      escape = true;
      continue;
    }
    if (inString) {
      if (c === quoteChar) {
        inString = false;
      }
    } else {
      if (c === "'" || c === '"') {
        inString = true;
        quoteChar = c;
      } else if (c === ';') {
        return sql.substring(startIndex, i + 1);
      }
    }
  }
  return null;
}

tableNames.forEach(t => {
  newSql += `-- ----------------------------------------------------------------------------\n`;
  newSql += `-- Table structure & Data for \`${t}\`\n`;
  newSql += `-- ----------------------------------------------------------------------------\n`;
  if (schemas[t]) {
    newSql += schemas[t] + '\n\n';
  }
  newSql += `DELETE FROM \`${t}\`;\n\n`;

  const insertBlock = getInsertBlock(t, rawSql);
  if (insertBlock) {
    newSql += insertBlock + '\n\n';
    console.log(`✅ Appended INSERT block for: ${t}`);
  } else {
    console.log(`ℹ️ No INSERT block found for: ${t} (0 rows)`);
  }
});

newSql += `COMMIT;\n`;
newSql += `SET FOREIGN_KEY_CHECKS = 1;\n`;

fs.writeFileSync('samyuktha_mysql_dump.sql', newSql, 'utf8');
const sizeKb = (fs.statSync('samyuktha_mysql_dump.sql').size / 1024).toFixed(1);
console.log(`🎉 Successfully generated complete all-in-one samyuktha_mysql_dump.sql (${sizeKb} KB)!`);
