'use strict';
// Developer lab only. Catalogue entries never authorise a rental or a payout.
const url = 'https://api.clore.ai/v1/marketplace';
const positive = n => Number.isSafeInteger(n) && n > 0;

function catalogue(data) {
  if (data?.code !== 0 || !Array.isArray(data.servers)) throw Error('Marketplace unavailable');
  const offers = [];
  for (const server of data.servers) {
    const gpu = server?.specs?.gpu;
    const rate = server?.price?.on_demand?.bitcoin;
    if (server?.rented !== false || !positive(server.mrl) ||
        typeof gpu !== 'string' || !/^[0-9]+x NVIDIA [a-zA-Z0-9 ._+-]{1,72}$/.test(gpu) ||
        !Number.isFinite(rate) || rate <= 0) continue;
    const sats = Math.round(rate * 1e8);
    if (!positive(sats) || sats / 1e8 !== rate) continue;
    offers.push({gpu, maxHours: server.mrl, listedSats: sats,
      billingPeriod: 'unverified', miningAllowed: 'unverified', bookable: false});
  }
  return offers;
}

async function readClore(key, request = globalThis.fetch) {
  if (typeof key !== 'string' || !/^[!-~]{1,512}$/.test(key)) throw Error('Missing or invalid key');
  try {
    const response = await request(url, {method:'GET', redirect:'error',
      headers:{auth:key}, signal:AbortSignal.timeout(10000)});
    if (!response.ok) throw Error();
    const chunks = [];
    let size = 0;
    for await (const chunk of response.body) {
      size += chunk.byteLength;
      if (size > 4194304) throw Error();
      chunks.push(chunk);
    }
    return catalogue(JSON.parse(Buffer.concat(chunks).toString('utf8')));
  } catch {
    throw Error('Marketplace unavailable');
  }
}

// Explicit hypothetical inputs. No provider fees or billing periods inferred.
function modelCost({dailySats, feeSats, maxHours, hours, capSats, expiresMs}, now = Date.now()) {
  if (![dailySats,maxHours,hours,capSats,expiresMs].every(positive) ||
      !Number.isSafeInteger(feeSats) || feeSats < 0 || !positive(now) ||
      hours > maxHours || expiresMs <= now) throw Error('Invalid or expired estimate');
  const total = (BigInt(dailySats) * BigInt(hours) + 23n) / 24n + BigInt(feeSats);
  if (total > BigInt(capSats)) throw Error('Budget exceeded');
  return {totalSats:Number(total), simulation:true, bookable:false};
}

module.exports = {catalogue, readClore, modelCost};
