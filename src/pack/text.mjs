// Format a text component node into JSON (1.21-1.21.4) or SNBT (1.21.5+).

function escapeDouble(str) {
  return String(str)
    .replace(/\\/g, "\\\\")
    .replace(/"/g, '\\"')
    .replace(/\n/g, "\\n");
}

function escapeSingle(str) {
  return String(str)
    .replace(/\\/g, "\\\\")
    .replace(/'/g, "\\'");
}

function toSnbtValue(val) {
  if (typeof val === "string") {
    return `"${escapeDouble(val)}"`;
  }
  if (typeof val === "boolean" || typeof val === "number") {
    return String(val);
  }
  if (Array.isArray(val)) {
    return `[${val.map((item) => toSnbtValue(item)).join(",")}]`;
  }
  if (val && typeof val === "object") {
    const entries = Object.entries(val).filter(([, v]) => v !== undefined);
    return `{${entries.map(([k, v]) => `${k}:${toSnbtValue(v)}`).join(",")}}`;
  }
  throw new Error(`Unsupported SNBT value type: ${typeof val}`);
}

function normalizeComponentForBand(node, band) {
  if (typeof node === "string") {
    return node;
  }
  if (Array.isArray(node)) {
    return node.map((item) => normalizeComponentForBand(item, band));
  }
  if (!node || typeof node !== "object") {
    return node;
  }

  const out = {};
  for (const [k, v] of Object.entries(node)) {
    if (v === undefined) continue;
    if (k === "click") {
      if (band.syntax === "json") {
        out.clickEvent = {
          action: v.action,
          value: v.action === "run_command" ? v.command : v.url,
        };
      } else {
        if (v.action === "run_command") {
          out.click_event = { action: "run_command", command: v.command };
        } else if (v.action === "open_url") {
          out.click_event = { action: "open_url", url: v.url };
        } else {
          throw new Error(`Unsupported click action: ${v.action}`);
        }
      }
      continue;
    }
    if (k === "hover") {
      if (band.syntax === "json") {
        out.hoverEvent = {
          action: "show_text",
          contents: v,
        };
      } else {
        out.hover_event = {
          action: "show_text",
          value: v,
        };
      }
      continue;
    }
    if (k === "extra") {
      out.extra = normalizeComponentForBand(v, band);
      continue;
    }
    out[k] = v;
  }
  return out;
}

export function formatText(node, band) {
  const normalized = normalizeComponentForBand(node, band);
  if (band.syntax === "json") {
    return JSON.stringify(normalized);
  }
  return toSnbtValue(normalized);
}

export function tellraw(selector, node, band) {
  return `tellraw ${selector} ${formatText(node, band)}`;
}

export function titleCmd(selector, slot, node, band) {
  return `title ${selector} ${slot} ${formatText(node, band)}`;
}

/**
 * Format /give command for one of the 4 elemental runes.
 * Uses JSON strings on 1.21-1.21.4 and SNBT + item_model on 1.21.5+.
 */
export function giveRuneCmd(selector, rune, band) {
  const customData = `minecraft:custom_data={sr_rune:"${rune.id}"}`;
  const glint = "minecraft:enchantment_glint_override=true";

  if (band.syntax === "json") {
    const nameJson = JSON.stringify({
      text: rune.name,
      color: rune.color,
      italic: false,
      bold: true,
    });
    const loreJson = JSON.stringify({
      text: rune.lore,
      color: "gray",
      italic: false,
    });
    const components = [
      customData,
      glint,
      `minecraft:custom_name='${escapeSingle(nameJson)}'`,
      `minecraft:lore=['${escapeSingle(loreJson)}']`,
    ];
    return `give ${selector} minecraft:carrot_on_a_stick[${components.join(",")}] 1`;
  }

  const nameSnbt = toSnbtValue({
    text: rune.name,
    color: rune.color,
    italic: false,
    bold: true,
  });
  const loreSnbt = toSnbtValue([
    {
      text: rune.lore,
      color: "gray",
      italic: false,
    },
  ]);
  const components = [
    customData,
    glint,
    `minecraft:custom_name=${nameSnbt}`,
    `minecraft:lore=${loreSnbt}`,
  ];
  if (band.hasItemModel) {
    components.push(`minecraft:item_model="${rune.itemModel}"`);
  }
  return `give ${selector} minecraft:carrot_on_a_stick[${components.join(",")}] 1`;
}

/**
 * Format /summon NBT snippet for CustomName + optional equipment.
 * Handles 1.21.5+ switch from HandItems/ArmorItems to equipment map.
 */
export function summonMobCmd(entityType, pos, opts, band) {
  const fields = [];
  if (opts.customName) {
    if (band.syntax === "json") {
      const json = JSON.stringify(opts.customName);
      fields.push(`CustomName:'${escapeSingle(json)}'`);
    } else {
      fields.push(`CustomName:${toSnbtValue(opts.customName)}`);
    }
    fields.push("CustomNameVisible:1b");
  }
  if (opts.tags && opts.tags.length > 0) {
    fields.push(`Tags:[${opts.tags.map((t) => `"${escapeDouble(t)}"`).join(",")}]`);
  }
  if (opts.persistenceRequired) {
    fields.push("PersistenceRequired:1b");
  }
  if (opts.glowing) {
    fields.push("Glowing:1b");
  }
  if (opts.equipment) {
    const eq = opts.equipment;
    if (band.syntax === "json") {
      const main = eq.mainhand
        ? `{id:"${eq.mainhand}",count:1}`
        : "{}";
      const off = eq.offhand
        ? `{id:"${eq.offhand}",count:1}`
        : "{}";
      fields.push(`HandItems:[${main},${off}]`);
      const feet = eq.feet ? `{id:"${eq.feet}",count:1}` : "{}";
      const legs = eq.legs ? `{id:"${eq.legs}",count:1}` : "{}";
      const chest = eq.chest ? `{id:"${eq.chest}",count:1}` : "{}";
      const head = eq.head ? `{id:"${eq.head}",count:1}` : "{}";
      fields.push(`ArmorItems:[${feet},${legs},${chest},${head}]`);
    } else {
      const slots = Object.entries(eq)
        .filter(([, id]) => Boolean(id))
        .map(([slot, id]) => `${slot}:{id:"${id}",count:1}`);
      if (slots.length > 0) {
        fields.push(`equipment:{${slots.join(",")}}`);
      }
    }
  }
  return `summon ${entityType} ${pos} {${fields.join(",")}}`;
}
