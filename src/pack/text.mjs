// Format text components, /give commands, and /summon entity data across MC 1.16.5-26.4.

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
 * Uses legacy NBT on 1.16.5-1.20.4, JSON components on 1.20.5-1.21.4, and SNBT + item_model on 1.21.5+.
 */
export function giveRuneCmd(selector, rune, band) {
  const nameObj = {
    text: rune.name,
    color: rune.color,
    italic: false,
    bold: true,
  };
  const loreObj = {
    text: rune.lore,
    color: "gray",
    italic: false,
  };

  if (band.itemFormat === "nbt") {
    const nameJson = JSON.stringify(nameObj);
    const loreJson = JSON.stringify(loreObj);
    return `give ${selector} minecraft:carrot_on_a_stick{sr_rune:"${rune.id}",Enchantments:[{id:"minecraft:unbreaking",lvl:1s}],HideFlags:1,display:{Name:'${escapeSingle(nameJson)}',Lore:['${escapeSingle(loreJson)}']}} 1`;
  }

  const customData = `minecraft:custom_data={sr_rune:"${rune.id}"}`;
  const glint = "minecraft:enchantment_glint_override=true";

  if (band.syntax === "json") {
    const nameJson = JSON.stringify(nameObj);
    const loreJson = JSON.stringify(loreObj);
    const components = [
      customData,
      glint,
      `minecraft:custom_name='${escapeSingle(nameJson)}'`,
      `minecraft:lore=['${escapeSingle(loreJson)}']`,
    ];
    return `give ${selector} minecraft:carrot_on_a_stick[${components.join(",")}] 1`;
  }

  const nameSnbt = toSnbtValue(nameObj);
  const loreSnbt = toSnbtValue([loreObj]);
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
 * Handles legacy_nbt (1.16.5-1.20.4 Count:1b), components_hands (1.20.5-1.21.4 count:1),
 * and equipment map (1.21.5+ count:1).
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
    if (band.equipFormat === "legacy_nbt" || band.equipFormat === "components_hands") {
      const countField = band.equipFormat === "legacy_nbt" ? "Count:1b" : "count:1";
      const fmtItem = (id) => (id ? `{id:"${id}",${countField}}` : "{}");
      fields.push(`HandItems:[${fmtItem(eq.mainhand)},${fmtItem(eq.offhand)}]`);
      fields.push(
        `ArmorItems:[${fmtItem(eq.feet)},${fmtItem(eq.legs)},${fmtItem(eq.chest)},${fmtItem(eq.head)}]`,
      );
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
