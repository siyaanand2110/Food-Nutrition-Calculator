package nutritrack.ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;
import javax.swing.BorderFactory;
import javax.swing.JProgressBar;
import javax.swing.JPanel;
import javax.swing.JLabel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import nutritrack.database.NutritionDAO;
import nutritrack.integration.CurrentUserProvider;
import nutritrack.model.DailyGoals;
import nutritrack.model.DailyNutrition;
import nutritrack.model.Nutrition;
import nutritrack.service.NutritionAnalyticsService;
import nutritrack.usermanagement.ui.Theme;
import nutritrack.utils.UIConstants;

/** Daily nutrition summaries and weekly trends using actual database totals and Java2D. */
public class NutritionAnalyticsPanel extends JPanel {
    private final CurrentUserProvider user;
    private final NutritionAnalyticsService service = new NutritionAnalyticsService();
    private final JLabel status = new JLabel(" ");
    private final JLabel weeklySummary = new JLabel("Loading weekly summary…");
    private final List<MetricCard> metricCards = new ArrayList<>();
    private final List<MetricChart> charts = List.of(
            new MetricChart("Calories (kcal)", Nutrition::getTotalCalories),
            new MetricChart("Protein (g)", Nutrition::getTotalProtein),
            new MetricChart("Carbohydrates (g)", Nutrition::getTotalCarbs),
            new MetricChart("Fat (g)", Nutrition::getTotalFats));

    public NutritionAnalyticsPanel() { this(null); }

    public NutritionAnalyticsPanel(CurrentUserProvider user) {
        this.user = user;
        setLayout(new java.awt.BorderLayout());
        setBackground(UIConstants.BACKGROUND_COLOR);
        JPanel content = new JPanel();
        content.setLayout(new javax.swing.BoxLayout(content, javax.swing.BoxLayout.Y_AXIS));
        content.setBackground(UIConstants.BACKGROUND_COLOR);
        content.setBorder(new EmptyBorder(18, 20, 18, 20));

        JLabel title = new JLabel("Nutrition Analytics");
        title.setFont(UIConstants.FONT_TITLE);
        title.setForeground(UIConstants.PRIMARY_DARK);
        title.setAlignmentX(LEFT_ALIGNMENT);
        content.add(title);
        content.add(javax.swing.Box.createVerticalStrut(12));

        JPanel cards = new JPanel(new GridLayout(1, 4, 12, 0));
        cards.setOpaque(false);
        cards.setAlignmentX(LEFT_ALIGNMENT);
        cards.add(metricCard("Today's calories", "kcal", Nutrition::getTotalCalories, DailyGoals::getCalories));
        cards.add(metricCard("Protein", "g", Nutrition::getTotalProtein, DailyGoals::getProtein));
        cards.add(metricCard("Carbohydrates", "g", Nutrition::getTotalCarbs, DailyGoals::getCarbohydrates));
        cards.add(metricCard("Fat", "g", Nutrition::getTotalFats, DailyGoals::getFats));
        cards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 132));
        content.add(cards);
        content.add(javax.swing.Box.createVerticalStrut(12));

        JPanel summaryCard = Theme.card();
        summaryCard.setLayout(new java.awt.BorderLayout());
        summaryCard.setBorder(new EmptyBorder(12, 14, 12, 14));
        JLabel weekHeading = new JLabel("Weekly nutrition summary");
        weekHeading.setFont(UIConstants.FONT_SUBTITLE);
        weekHeading.setForeground(UIConstants.PRIMARY_DARK);
        summaryCard.add(weekHeading, java.awt.BorderLayout.NORTH);
        weeklySummary.setBorder(new EmptyBorder(8, 0, 0, 0));
        summaryCard.add(weeklySummary, java.awt.BorderLayout.CENTER);
        summaryCard.setAlignmentX(LEFT_ALIGNMENT);
        summaryCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));
        content.add(summaryCard);
        content.add(javax.swing.Box.createVerticalStrut(12));

        JLabel trendsHeading = new JLabel("Last 7 days · recorded nutrition");
        trendsHeading.setFont(UIConstants.FONT_SUBTITLE);
        trendsHeading.setForeground(UIConstants.PRIMARY_DARK);
        trendsHeading.setAlignmentX(LEFT_ALIGNMENT);
        content.add(trendsHeading);
        content.add(javax.swing.Box.createVerticalStrut(8));
        JPanel chartGrid = new JPanel(new GridLayout(2, 2, 12, 12));
        chartGrid.setOpaque(false);
        chartGrid.setAlignmentX(LEFT_ALIGNMENT);
        charts.forEach(chartGrid::add);
        chartGrid.setPreferredSize(new Dimension(900, 410));
        chartGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 410));
        content.add(chartGrid);

        status.setForeground(UIConstants.TEXT_MUTED);
        status.setBorder(new EmptyBorder(8, 0, 0, 0));
        status.setAlignmentX(LEFT_ALIGNMENT);
        content.add(status);
        add(content, java.awt.BorderLayout.CENTER);
        refresh();
    }

    private MetricCard metricCard(String title, String unit, ToDoubleFunction<Nutrition> actualValue,
            ToDoubleFunction<DailyGoals> goalValue) {
        MetricCard card = new MetricCard(title, unit, actualValue, goalValue);
        metricCards.add(card);
        return card;
    }

    private void refresh() {
        try {
            LocalDate today = LocalDate.now();
            Nutrition daily = service.daily(today);
            DailyGoals goals = user == null ? null : new NutritionDAO().findGoals(user.getCurrentUserId());
            for (MetricCard card : metricCards) card.update(daily, goals, user == null);

            Nutrition currentWeek = service.currentWeek(today);
            Nutrition previousWeek = service.previousWeek(today);
            Nutrition month = service.monthly(YearMonth.from(today));
            weeklySummary.setText(String.format("<html>This week: %.1f kcal · protein %.1f g · carbs %.1f g · fat %.1f g"
                            + "<br>Previous week: %.1f kcal · protein %.1f g · carbs %.1f g · fat %.1f g"
                            + "<br>This month: %.1f kcal · protein %.1f g · carbs %.1f g · fat %.1f g</html>",
                    currentWeek.getTotalCalories(), currentWeek.getTotalProtein(), currentWeek.getTotalCarbs(), currentWeek.getTotalFats(),
                    previousWeek.getTotalCalories(), previousWeek.getTotalProtein(), previousWeek.getTotalCarbs(), previousWeek.getTotalFats(),
                    month.getTotalCalories(), month.getTotalProtein(), month.getTotalCarbs(), month.getTotalFats()));
            List<DailyNutrition> weekDays = service.dateWise(today.minusDays(6), today);
            charts.forEach(chart -> chart.setDays(weekDays));
            status.setText("Daily totals use recorded meals. Meal records are app-wide because meals are not linked to a user.");
        } catch (RuntimeException ex) {
            weeklySummary.setText("Nutrition analytics could not be loaded.");
            status.setText(ex.getMessage());
            charts.forEach(chart -> chart.setDays(null));
        }
    }

    private static final class MetricCard extends JPanel {
        private final ToDoubleFunction<Nutrition> actualValue;
        private final ToDoubleFunction<DailyGoals> goalValue;
        private final String unit;
        private final JLabel value = new JLabel("—");
        private final JProgressBar bar = new JProgressBar(0, 100);

        MetricCard(String title, String unit, ToDoubleFunction<Nutrition> actualValue,
                ToDoubleFunction<DailyGoals> goalValue) {
            this.actualValue = actualValue;
            this.goalValue = goalValue;
            this.unit = unit;
            setLayout(new javax.swing.BoxLayout(this, javax.swing.BoxLayout.Y_AXIS));
            setBackground(Color.WHITE);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createLineBorder(UIConstants.BORDER_COLOR), new EmptyBorder(12, 14, 12, 14)));
            JLabel heading = new JLabel(title);
            heading.setForeground(UIConstants.TEXT_MUTED);
            value.setFont(UIConstants.FONT_SUBTITLE);
            value.setForeground(UIConstants.TEXT_PRIMARY);
            bar.setStringPainted(true);
            bar.setForeground(UIConstants.PRIMARY_COLOR);
            add(heading);
            add(javax.swing.Box.createVerticalStrut(5));
            add(value);
            add(javax.swing.Box.createVerticalStrut(5));
            add(bar);
        }

        void update(Nutrition daily, DailyGoals goals, boolean guest) {
            double actual = actualValue.applyAsDouble(daily);
            value.setText(String.format(java.util.Locale.ROOT, "%.1f %s", actual, unit));
            double goal = goals == null ? 0 : goalValue.applyAsDouble(goals);
            if (goal > 0) {
                int percent = (int) Math.min(100, Math.round(actual * 100 / goal));
                bar.setValue(percent);
                bar.setString(String.format(java.util.Locale.ROOT, "%.1f / %.1f %s · %d%%", actual, goal, unit, percent));
            } else {
                bar.setValue(0);
                bar.setString(guest ? "Sign in to compare with saved goals" : "No goal set");
            }
        }
    }

    private static final class MetricChart extends JPanel {
        private final ToDoubleFunction<Nutrition> metric;
        private List<DailyNutrition> days;

        MetricChart(String title, ToDoubleFunction<Nutrition> metric) {
            this.metric = metric;
            setBackground(Color.WHITE);
            setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(UIConstants.BORDER_COLOR),
                    BorderFactory.createTitledBorder(title)));
            setPreferredSize(new Dimension(400, 190));
        }

        void setDays(List<DailyNutrition> values) { days = values; repaint(); }

        @Override protected void paintComponent(java.awt.Graphics graphics) {
            super.paintComponent(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int left = 46, right = getWidth() - 16, top = 24, bottom = getHeight() - 35;
            g.setColor(UIConstants.BORDER_COLOR);
            g.drawLine(left, top, left, bottom);
            g.drawLine(left, bottom, right, bottom);
            if (days == null || days.isEmpty()) {
                g.setColor(UIConstants.TEXT_MUTED);
                g.drawString("No recorded nutrition data", left + 8, top + 25);
                g.dispose();
                return;
            }
            double max = 1;
            for (DailyNutrition day : days) max = Math.max(max, metric.applyAsDouble(day.getNutrition()));
            int width = Math.max(1, right - left), height = Math.max(1, bottom - top);
            int slot = Math.max(1, width / days.size());
            g.setColor(UIConstants.TEXT_MUTED);
            g.drawString(String.format(java.util.Locale.ROOT, "%.1f", max), 4, top + 4);
            for (int i = 0; i < days.size(); i++) {
                DailyNutrition day = days.get(i);
                int barHeight = (int) Math.round(metric.applyAsDouble(day.getNutrition()) / max * (height - 8));
                int x = left + i * slot;
                g.setColor(UIConstants.PRIMARY_COLOR);
                g.fillRoundRect(x + 1, bottom - barHeight, Math.max(2, slot - 3), barHeight, 5, 5);
                if (days.size() <= 7) {
                    g.setColor(UIConstants.TEXT_MUTED);
                    g.drawString(day.getDate().getMonthValue() + "/" + day.getDate().getDayOfMonth(), x - 3, getHeight() - 8);
                }
            }
            g.dispose();
        }
    }
}
