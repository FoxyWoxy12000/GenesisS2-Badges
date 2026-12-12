const fs = require('fs');
const http = require('http');
const crypto = require('crypto');
const {
    Client, GatewayIntentBits, Events, REST, Routes,
    SlashCommandBuilder, MessageFlags,
} = require('discord.js');
const config = require('./config.json');

// ---------- tiny JSON "database" ----------
const DB_FILE = './data.json';
let db = {
    links: {},          // discordId -> minecraft uuid
    discordByUuid: {},  // minecraft uuid -> discordId
    badges: {},         // uuid -> [badge ids]  (latest list the mod sent)
    completions: {},    // uuid -> rank (1..3)
};
if (fs.existsSync(DB_FILE)) db = { ...db, ...JSON.parse(fs.readFileSync(DB_FILE, 'utf8')) };
const save = () => fs.writeFileSync(DB_FILE, JSON.stringify(db, null, 2));

// ---------- link code check (same HMAC the mod uses) ----------
function verifyToken(token) {
    const parts = token.trim().split('.');
    if (parts.length !== 3) return null;
    const [uuid, ts, sig] = parts;

    const expected = crypto.createHmac('sha256', config.sharedSecret)
        .update(`${uuid}.${ts}`).digest('hex').slice(0, 16);
    const a = Buffer.from(sig);
    const b = Buffer.from(expected);
    if (a.length !== b.length || !crypto.timingSafeEqual(a, b)) return null;

    const age = Date.now() / 1000 - parseInt(ts, 36);
    if (age < -60 || age > 600) return null; // valid for 10 minutes
    return uuid;
}

// ---------- roles ----------
const client = new Client({ intents: [GatewayIntentBits.Guilds] });

async function syncRoles(discordId) {
    const uuid = db.links[discordId];
    if (!uuid) return;

    const guild = await client.guilds.fetch(config.guildId);
    const member = await guild.members.fetch(discordId).catch(() => null);
    if (!member) return;

    const wanted = (db.badges[uuid] || []).map((id) => config.badgeRoles[id]);
    if (db.completions[uuid]) wanted.push(config.completionRoleId);

    for (const roleId of wanted.filter(Boolean)) {
        if (!member.roles.cache.has(roleId)) {
            await member.roles.add(roleId).catch((e) => console.error('Role add failed:', e.message));
        }
    }
}

// ---------- /link command ----------
client.once(Events.ClientReady, async () => {
    const rest = new REST().setToken(config.token);
    const linkCommand = new SlashCommandBuilder()
        .setName('link')
        .setDescription('Link your Minecraft account (run /link in-game first)')
        .addStringOption((o) => o.setName('code').setDescription('The code from /link in Minecraft').setRequired(true));

    await rest.put(Routes.applicationGuildCommands(client.user.id, config.guildId), {
        body: [linkCommand.toJSON()],
    });
    console.log(`Logged in as ${client.user.tag}`);
});

client.on(Events.InteractionCreate, async (i) => {
    if (!i.isChatInputCommand() || i.commandName !== 'link') return;
    const reply = (content) => i.reply({ content, flags: MessageFlags.Ephemeral });

    const uuid = verifyToken(i.options.getString('code', true));
    if (!uuid) return reply('That code is invalid or expired. Run /link in Minecraft again.');

    const owner = db.discordByUuid[uuid];
    if (owner && owner !== i.user.id) return reply('That Minecraft account is already linked to someone else.');

    // one Minecraft account per Discord user: drop their old link
    const old = db.links[i.user.id];
    if (old && old !== uuid) delete db.discordByUuid[old];

    db.links[i.user.id] = uuid;
    db.discordByUuid[uuid] = i.user.id;
    save();

    await reply('Linked! Your badge roles are being applied.');
    await syncRoles(i.user.id);
});

// ---------- HTTP endpoint the mod talks to ----------
const server = http.createServer((req, res) => {
    if (req.method !== 'POST' || req.headers.authorization !== `Bearer ${config.sharedSecret}`) {
        res.writeHead(401).end();
        return;
    }

    let body = '';
    req.on('data', (chunk) => (body += chunk));
    req.on('end', async () => {
        try {
            const data = JSON.parse(body);

            if (req.url === '/sync') {
                db.badges[data.uuid] = data.badges;
            } else if (req.url === '/completion') {
                db.completions[data.uuid] = data.rank;
            } else {
                res.writeHead(404).end();
                return;
            }
            save();

            const discordId = db.discordByUuid[data.uuid];
            if (discordId) await syncRoles(discordId);
            res.writeHead(200).end('ok');
        } catch (e) {
            console.error(e);
            res.writeHead(500).end();
        }
    });
});
server.listen(config.port, '127.0.0.1', () => console.log(`Listening on 127.0.0.1:${config.port}`));

client.login(config.token);