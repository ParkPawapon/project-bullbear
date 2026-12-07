package game.bullbear.presentation.screen;

import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Touchable;
import com.badlogic.gdx.scenes.scene2d.ui.Table;
import game.bullbear.presentation.theme.FontFamily;
import game.bullbear.presentation.theme.PixelTheme;
import game.bullbear.presentation.ui.Outline;

/** 03 Ledger: settings, written in the book on the desk. There is no language choice. */
final class LedgerScene implements SceneView {
    private static final float BOOK_WIDTH = 920;
    private static final float BOOK_HEIGHT = 540;
    private static final float PAGE_WIDTH = (BOOK_WIDTH - 32) / 2;
    /** The page's width inside its margins; a note longer than this wraps. */
    private static final float TEXT = PAGE_WIDTH - 60;
    private static final float ROW = 48;
    private static final float CHECK = 22;
    private static final float SLIDER = 200;

    @Override
    public void build(Group root, SceneContext context) {
        var strings = context.strings();
        var room = DeskScene.draw(root, context, strings.get("ledger.voice"));
        Paper.dim(root, context, PixelTheme.DIM);

        var book = new Table();
        book.setBackground(
                Terminal.box(
                        context, PixelTheme.COVER, PixelTheme.COVER_EDGE, 2, Outline.Style.SOLID));
        book.pad(16);
        book.add(left(context)).width(PAGE_WIDTH).height(BOOK_HEIGHT - 32);
        book.add(
                        right(
                                context,
                                () -> {
                                    var plate =
                                            context.session().hasSave()
                                                    ? game.bullbear.presentation.theme.Plate.DESK
                                                    : game.bullbear.presentation.theme.Plate
                                                            .DESK_EMPTY;
                                    room.setDrawable(context.plate(plate).getDrawable());
                                }))
                .width(PAGE_WIDTH)
                .height(BOOK_HEIGHT - 32);
        book.setSize(BOOK_WIDTH, BOOK_HEIGHT);
        Paper.place(root, context, book, 0, 10);
        spine(root, context, book);
    }

    private static Table page(SceneContext context, String title, String note) {
        var page = new Table();
        page.setBackground(context.ui().fill(PixelTheme.PAGE));
        page.pad(26, 30, 26, 30);
        page.top().left();
        page.defaults().left().growX();
        page.add(Paper.heading(context, title, 36)).padBottom(10).row();
        page.add(context.ui().paragraph(note, FontFamily.TYPEWRITER, 13, PixelTheme.INK_SOFT))
                .width(TEXT)
                .padBottom(12)
                .row();
        return page;
    }

    private static Table left(SceneContext context) {
        var strings = context.strings();
        var settings = context.session().settings();
        var page =
                page(context, strings.get("ledger.settings"), strings.get("ledger.settings.note"));
        var volume = new Table[1];
        row(
                context,
                page,
                strings.get("ledger.sound"),
                strings.get("ledger.sound.note"),
                Paper.check(
                        context,
                        settings::sound,
                        () -> {
                            settings.toggleSound();
                            volume[0].clearChildren();
                            volume[0].add(volumeSlider(context)).width(SLIDER);
                        }),
                CHECK,
                CHECK,
                true);
        volume[0] = new Table();
        volume[0].add(volumeSlider(context)).width(SLIDER);
        row(context, page, strings.get("ledger.volume"), null, volume[0], SLIDER, 14, true);
        var window = Paper.select(context, settings::window, settings::nextWindow);
        row(context, page, strings.get("ledger.window"), null, window, 124, 40, false);
        page.add().expandY();
        return page;
    }

    private static Actor volumeSlider(SceneContext context) {
        var settings = context.session().settings();
        return Paper.slider(
                context, settings.volume(), settings.volumeEnabled(), settings::setVolume);
    }

    private static Table right(SceneContext context, Runnable refreshRoom) {
        var strings = context.strings();
        var settings = context.session().settings();
        var page = page(context, strings.get("ledger.room"), strings.get("ledger.room.note"));
        row(
                context,
                page,
                strings.get("ledger.motion"),
                null,
                Paper.check(context, settings::motion, settings::toggleMotion),
                CHECK,
                CHECK,
                true);
        row(
                context,
                page,
                strings.get("ledger.grain"),
                null,
                Paper.slider(context, settings.grain(), true, settings::setGrain),
                SLIDER,
                14,
                true);
        row(
                context,
                page,
                strings.get("ledger.lens"),
                strings.get("ledger.lens.note"),
                Paper.select(
                        context,
                        () -> settings.lens().label(),
                        () -> {
                            settings.nextLens();
                            refreshRoom.run();
                        }),
                124,
                40,
                true);
        row(
                context,
                page,
                strings.get("ledger.diagnostics"),
                strings.get("ledger.diagnostics.note"),
                Paper.check(context, settings::diagnostics, settings::toggleDiagnostics),
                CHECK,
                CHECK,
                true);
        page.add().expandY().row();
        var foot = new Table();
        foot.add(
                        Paper.type(
                                context,
                                strings.get("title") + " v" + context.version(),
                                12,
                                PixelTheme.INK_SOFT,
                                2))
                .expandX()
                .left();
        foot.add(
                Paper.button(
                        context,
                        strings.get("ledger.close"),
                        PixelTheme.INK_HEAVY,
                        16,
                        -1,
                        context::back));
        page.add(foot);
        return page;
    }

    /** A labelled row; {@code width} and {@code height} size the control on the right. */
    private static void row(
            SceneContext context,
            Table page,
            String label,
            String note,
            Actor control,
            float width,
            float height,
            boolean ruled) {
        var line = new Table();
        line.add(Paper.type(context, label, 15, PixelTheme.INK, 2)).left();
        if (note != null) {
            line.add(Paper.type(context, note, 12, PixelTheme.INK_SOFT, 0)).left().padLeft(8);
        }
        line.add().expandX();
        line.add(control).size(width, height);
        page.add(line).height(ROW).row();
        if (ruled) {
            page.add(Paper.rule(context, PixelTheme.RULE)).height(1).row();
        }
    }

    /** The shadow along the spine where the pages bend into the binding. */
    private static void spine(Group root, SceneContext context, Table book) {
        float middle = book.getX() + BOOK_WIDTH / 2;
        for (int step = 0; step < 9; step++) {
            float alpha = 0.32f * (1 - step / 9f);
            int rgba = Math.round(alpha * 255);
            for (int side : new int[] {-1, 1}) {
                var band = context.ui().block(rgba);
                band.setTouchable(Touchable.disabled);
                band.setBounds(
                        side < 0 ? middle - (step + 1) * 2 : middle + step * 2,
                        book.getY() + 16,
                        2,
                        BOOK_HEIGHT - 32);
                root.addActor(band);
            }
        }
    }
}
