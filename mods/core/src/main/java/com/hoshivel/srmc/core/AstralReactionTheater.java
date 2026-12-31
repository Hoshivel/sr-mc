package com.hoshivel.srmc.core;

/**
 * Mode 3: Dual-tab Astral Codex & Elemental Alchemy Trials.
 * Tab 0 (TAB_CODEX): Animated 5x5 elemental reaction theater and official UTM portal cards.
 * Tab 1 (TAB_TRIALS): 8 playable Elemental Alchemy puzzle trials powered by AlchemyTrialEngine.
 */
public final class AstralReactionTheater {
    public static final int TAB_CODEX = 0;
    public static final int TAB_TRIALS = 1;

    public static final class ReactionDemo {
        public final String labelKey;
        public final int baseTerrain;
        public final int midTerrain;
        public final int endTerrain;
        public final int iconA;
        public final int iconB;

        public ReactionDemo(String labelKey, int baseTerrain, int midTerrain, int endTerrain, int iconA, int iconB) {
            this.labelKey = labelKey;
            this.baseTerrain = baseTerrain;
            this.midTerrain = midTerrain;
            this.endTerrain = endTerrain;
            this.iconA = iconA;
            this.iconB = iconB;
        }
    }

    public static final class PortalCard {
        public final String labelKey;
        public final String url;
        public final int accentArgb;
        public final int iconX;
        public final int iconY;

        public PortalCard(String labelKey, String url, int accentArgb, int iconX, int iconY) {
            this.labelKey = labelKey;
            this.url = url;
            this.accentArgb = accentArgb;
            this.iconX = iconX;
            this.iconY = iconY;
        }
    }

    public static final ReactionDemo[] REACTIONS = {
            new ReactionDemo("codex.r_melt", AstralWorldState.SNOW, AstralWorldState.FIRE, AstralWorldState.WATER, 0, 1),
            new ReactionDemo("codex.r_steam", AstralWorldState.WATER, AstralWorldState.FIRE, AstralWorldState.STEAM, 0, 2),
            new ReactionDemo("codex.r_wild", AstralWorldState.FOREST, AstralWorldState.FIRE, AstralWorldState.FIRE, 0, 6),
            new ReactionDemo("codex.r_freeze", AstralWorldState.WATER, AstralWorldState.SNOW, AstralWorldState.ICE, 1, 2),
            new ReactionDemo("codex.r_push", AstralWorldState.STONE, AstralWorldState.RUIN, AstralWorldState.VOID, 3, 5),
    };

    public static final PortalCard[] PORTALS = {
            new PortalCard("portal.demo", SrConstants.URL_DEMO, 0xFF43CBE0, 8, 3),
            new PortalCard("portal.site", SrConstants.URL_SITE, 0xFFE5C372, 9, 3),
            new PortalCard("portal.repo", SrConstants.URL_REPO, 0xFF9D5EFF, 10, 3),
            new PortalCard("portal.hub", SrConstants.URL_ECOSYSTEM, 0xFF64BD65, 15, 3),
            new PortalCard("portal.issues", SrConstants.URL_ISSUES, 0xFFFF8C24, 14, 4),
    };

    public int tab = TAB_CODEX;
    public int activeReaction = 0;
    public final AlchemyTrialEngine trials;

    public AstralReactionTheater() {
        this(null);
    }

    public AstralReactionTheater(AstralWorldState linkedWorld) {
        this.trials = new AlchemyTrialEngine(linkedWorld);
    }

    public void bindWorld(AstralWorldState linkedWorld) {
        this.trials.bindWorld(linkedWorld);
    }

    public void setTab(int tab) {
        this.tab = (tab == TAB_TRIALS) ? TAB_TRIALS : TAB_CODEX;
    }

    public void toggleTab() {
        this.tab = (this.tab == TAB_CODEX) ? TAB_TRIALS : TAB_CODEX;
    }

    public boolean isTrialsTab() {
        return this.tab == TAB_TRIALS;
    }

    public void selectReaction(int idx) {
        if (idx >= 0 && idx < REACTIONS.length) {
            activeReaction = idx;
        }
    }

    public void update(float dt) {
        trials.update(dt);
    }

    public AstralWorldState getActiveBoard(float timeSeconds) {
        return tab == TAB_TRIALS ? trials.board : buildStage(timeSeconds);
    }

    public AstralWorldState buildStage(float timeSeconds) {
        AstralWorldState s = new AstralWorldState();
        s.clearStructures();
        ReactionDemo r = REACTIONS[activeReaction];
        float phase = (timeSeconds % 3.6f) / 3.6f;
        for (int y = 0; y < AstralWorldState.SIZE; y++) {
            for (int x = 0; x < AstralWorldState.SIZE; x++) {
                s.setFaction(x, y, AstralWorldState.FACTION_NONE);
                if (x < 1 || y < 1 || x > 5 || y > 5) {
                    s.setTerrain(x, y, AstralWorldState.VOID);
                    s.setHeight(x, y, 0);
                    continue;
                }
                int d = Math.abs(x - 3) + Math.abs(y - 3);
                s.setHeight(x, y, d == 0 ? 2 : (d <= 2 ? 2 : 1));
                if (phase < 0.35f) {
                    s.setTerrain(x, y, r.baseTerrain);
                } else if (phase < 0.65f) {
                    s.setTerrain(x, y, d <= 1 ? r.midTerrain : r.baseTerrain);
                } else {
                    s.setTerrain(x, y, d <= 2 ? r.endTerrain : r.baseTerrain);
                }
            }
        }
        return s;
    }
}
