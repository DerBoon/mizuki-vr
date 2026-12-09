---
name: pfp-animated
description: Register animated APNG profile frames in the Anisurge BFF shop (local disk under pfp-animated, stable UUID filenames). Use when adding shop frames, uploading APNGs for the avatar frame shop, or wiring equipped chatAvatarFrame URLs.
---

# PFP animated frames (shop)

## Storage layout

| Path | Purpose |
|------|---------|
| `PFP_ANIMATED_STORAGE_DIR` (default `./data/pfp-animated`) | APNG files named `{itemId}.png` |
| `SHOP_VIDEO_STORAGE_DIR` (default `./data/shop-videos`) | Optional preview `{itemId}.mp4` or `.webm` |
| Public URLs | `{API_PUBLIC_URL}/v1/media/pfp-animated/{id}.png` |
| DB table | `shop_items` — catalog; `user_shop_ownership` — purchases persist per account |

Each upload gets a **UUID** (`shop_items.id`). The file on disk uses that same id so asset URLs stay stable.

## Admin upload

1. Set `SHOP_ADMIN_SECRET` on the BFF.
2. Open `GET /admin/shop` on the API host (e.g. `https://db.anisurge.qzz.io/admin/shop`).
3. Submit: name, description, coin price, APNG file, optional preview video.

API: `POST /v1/admin/shop/items` with header `x-shop-admin-secret` and multipart fields `name`, `description`, `priceCoins`, `file`, optional `video`.

## User economy

- New users: `DEFAULT_USER_COINS` env (default **15**).
- Purchase: `POST /v1/shop/purchase` body `{ "itemId": "uuid" }` (Anisurge JWT).
- Ownership survives reinstall; equip via `PATCH /v1/me` `{ "equipped": { "chatAvatarFrame": "<assetUrl>", "chatAvatarFrameItemId": "<uuid>" } }`.

## App equip keys

Server reads (see `chatAvatarDecorations.ts`):

- Inner: `equipped.chatAvatarFrame` (preferred), `avatarFrame`, `frame`
- Outer: `equipped.chatAvatarOuter`, `avatarOuter`, `outerFrame`

Only URLs the user **owns** in `user_shop_ownership` are accepted on `PATCH /v1/me`.

## Reference assets

Offline samples: `services/anisurge-api/apng/` and `apng/discord-shop/` — import via admin upload, not auto-mounted.
