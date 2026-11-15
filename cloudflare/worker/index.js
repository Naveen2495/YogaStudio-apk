const json = (data, status = 200, corsOrigin = '*') =>
  new Response(JSON.stringify(data), {
    status,
    headers: {
      'Content-Type': 'application/json',
      'Access-Control-Allow-Origin': corsOrigin,
      'Access-Control-Allow-Headers': 'Content-Type',
      'Access-Control-Allow-Methods': 'GET,POST,PUT,DELETE,OPTIONS',
    },
  });

const text = (body, status = 200, corsOrigin = '*') =>
  new Response(body, {
    status,
    headers: {
      'Content-Type': 'text/plain; charset=utf-8',
      'Access-Control-Allow-Origin': corsOrigin,
      'Access-Control-Allow-Headers': 'Content-Type',
      'Access-Control-Allow-Methods': 'GET,POST,PUT,DELETE,OPTIONS',
    },
  });

async function upsertSetting(db, key, value) {
  await db
    .prepare(`
      INSERT INTO settings (key, value, updated_at)
      VALUES (?, ?, datetime('now'))
      ON CONFLICT(key) DO UPDATE SET
        value=excluded.value,
        updated_at=datetime('now')
    `)
    .bind(key, value)
    .run();
}

export default {
  async fetch(request, env) {
    const origin = env.CORS_ORIGIN || '*';

    if (request.method === 'OPTIONS') {
      return text('ok', 200, origin);
    }

    const url = new URL(request.url);

    try {
      if (url.pathname === '/health') {
        return json({ ok: true, service: 'samyuktha-yoga-api' }, 200, origin);
      }

      if (url.pathname === '/api/packages' && request.method === 'GET') {
        const { results } = await env.DB.prepare('SELECT * FROM packages ORDER BY id ASC').all();
        return json(results, 200, origin);
      }

      if (url.pathname === '/api/packages' && request.method === 'POST') {
        const body = await request.json();
        const result = await env.DB.prepare(
          'INSERT INTO packages (name, type, duration, price, discounted_price) VALUES (?, ?, ?, ?, ?)',
        )
          .bind(body.name, body.type, body.duration, Number(body.price), body.discounted_price ?? null)
          .run();

        return json({ id: result.meta.last_row_id }, 201, origin);
      }

      if (url.pathname.startsWith('/api/packages/') && request.method === 'PUT') {
        const id = Number(url.pathname.split('/').pop());
        const body = await request.json();
        await env.DB.prepare(
          'UPDATE packages SET name = ?, type = ?, duration = ?, price = ?, discounted_price = ? WHERE id = ?',
        )
          .bind(body.name, body.type, body.duration, Number(body.price), body.discounted_price ?? null, id)
          .run();
        return json({ ok: true }, 200, origin);
      }

      if (url.pathname.startsWith('/api/packages/') && request.method === 'DELETE') {
        const id = Number(url.pathname.split('/').pop());
        await env.DB.prepare('DELETE FROM packages WHERE id = ?').bind(id).run();
        return json({ ok: true }, 200, origin);
      }

      if (url.pathname === '/api/attendance/stats' && request.method === 'GET') {
        const countResult = await env.DB.prepare('SELECT COUNT(*) as count FROM attendance_logs').first();
        const latestResult = await env.DB
          .prepare("SELECT date, time FROM attendance_logs ORDER BY date DESC, time DESC LIMIT 1")
          .first();

        return json(
          {
            total_logs: Number(countResult?.count || 0),
            last_sync: latestResult ? `${latestResult.date} ${latestResult.time}` : null,
          },
          200,
          origin,
        );
      }

      if (url.pathname === '/api/attendance/recent' && request.method === 'GET') {
        const { results } = await env.DB
          .prepare('SELECT id, date, time FROM attendance_logs ORDER BY date DESC, time DESC LIMIT 10')
          .all();
        return json(results, 200, origin);
      }

      return json({ error: 'Not found' }, 404, origin);
    } catch (error) {
      return json({ error: 'Internal error', details: error.message }, 500, origin);
    }
  },
};
