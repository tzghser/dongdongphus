"""Update only old local image URLs in the configured MySQL database.

Read-only by default. --apply writes a local field backup before updating.
"""
import argparse
import datetime
import json
import re
from pathlib import Path

import pymysql

BASE = Path(__file__).resolve().parents[3]
CONFIG = BASE / 'bookstore/springboot/src/main/resources/application.yml'
OLD = 'http://localhost:9091/files/download/'
NEW = 'http://localhost:22223/files/download/'
COLUMNS = [('admin', 'avatar'), ('banner', 'img'), ('goods', 'img'),
           ('order_detail', 'goods_img'), ('user', 'avatar')]


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--apply', action='store_true')
    args = parser.parse_args()
    text = CONFIG.read_text(encoding='utf-8')
    values = dict(re.findall(r'^    (url|username|password):\s*(.+)$', text, re.M))
    target = re.fullmatch(r'jdbc:mysql://([^:/]+):(\d+)/([^?]+)(?:\?.*)?', values['url'])
    if not target:
        raise RuntimeError('Unsupported datasource URL')
    host, port, database = target.groups()
    connection = pymysql.connect(
        host=host, port=int(port), database=database,
        user=values['username'], password=values['password'],
        charset='utf8mb4', connect_timeout=8, read_timeout=15,
        write_timeout=15, autocommit=False,
    )
    try:
        backup = {'database': database, 'old': OLD, 'new': NEW, 'fields': []}
        with connection.cursor() as cursor:
            for table, column in COLUMNS:
                query = f'SELECT id, `{column}` FROM `{table}` WHERE `{column}` LIKE %s'
                if args.apply:
                    query += ' FOR UPDATE'
                cursor.execute(query, (OLD + '%',))
                rows = cursor.fetchall()
                print(f'{table}.{column}: {len(rows)} old URLs')
                backup['fields'].append({'table': table, 'column': column,
                                         'rows': list(rows)})
            total = sum(len(field['rows']) for field in backup['fields'])
            if not args.apply or not total:
                connection.rollback()
                print(f'Total: {total}; no database changes')
                return
            stamp = datetime.datetime.now().strftime('%Y%m%d-%H%M%S-%f')
            backup_dir = BASE / 'backups'
            backup_dir.mkdir(exist_ok=True)
            backup_path = backup_dir / f'image-urls-{stamp}.json'
            with backup_path.open('x', encoding='utf-8') as handle:
                json.dump(backup, handle, ensure_ascii=False, indent=2)
            print(f'Backup saved: {backup_path}')
            for field in backup['fields']:
                table, column = field['table'], field['column']
                cursor.execute(
                    f'UPDATE `{table}` SET `{column}` = REPLACE(`{column}`, %s, %s) '
                    f'WHERE `{column}` LIKE %s', (OLD, NEW, OLD + '%'))
                if cursor.rowcount != len(field['rows']):
                    raise RuntimeError(f'Unexpected update count: {table}')
                cursor.execute(f'SELECT COUNT(*) FROM `{table}` WHERE `{column}` LIKE %s',
                               (OLD + '%',))
                if cursor.fetchone()[0]:
                    raise RuntimeError(f'Old URLs remain: {table}')
            connection.commit()
            print(f'Committed {total} image URL updates; old URL counts verified as zero')
    except Exception:
        connection.rollback()
        raise
    finally:
        connection.close()


if __name__ == '__main__':
    main()
