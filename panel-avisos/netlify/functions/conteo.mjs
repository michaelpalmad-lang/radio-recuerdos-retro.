// Número de suscripciones a los avisos (web e iPhone). Solo devuelve dos cifras,
// sin datos de nadie, para mostrarlas en el pie del panel antes de entrar.
import { getStore } from "@netlify/blobs";

const json = (status, data) =>
  new Response(JSON.stringify(data), {
    status,
    headers: { "Content-Type": "application/json; charset=utf-8", "Cache-Control": "public, max-age=60" },
  });

export default async () => {
  try {
    const store = getStore("suscripciones");
    const contar = async (prefix) => {
      let n = 0;
      for await (const page of store.list({ prefix, paginate: true })) n += page.blobs.length;
      return n;
    };
    const [web, iphone] = await Promise.all([contar("web/"), contar("iphone/")]);
    return json(200, { ok: true, web, iphone });
  } catch {
    return json(500, { ok: false });
  }
};

export const config = { path: "/api/conteo" };
