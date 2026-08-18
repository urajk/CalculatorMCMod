package com.SimpleCalc.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static java.lang.Math.pow;

public class CalcScreen extends Screen {
    //----------------------------------------------------------------------------------------------------------------------------------
    private static final int BOX_WIDTH = 160;
    private static final int BOX_HEIGHT = 20;
    private static final int GAP = 7;
    //----------------------------------------------------------------------------------------------------------------------------------
    private EditBox inputBox;
    private EditBox resultBox;
    //----------------------------------------------------------------------------------------------------------------------------------
    public CalcScreen() {
        super(Component.literal("Calculator"));
    }
    //----------------------------------------------------------------------------------------------------------------------------------
    @Override
    protected void init() {
        int centerX = this.width / 2;
        int startY = this.height / 2 - (BOX_HEIGHT * 2 + GAP) / 2;

        inputBox = new EditBox(
                this.font,
                centerX - BOX_WIDTH / 2,
                startY,
                BOX_WIDTH,
                BOX_HEIGHT,
                Component.literal("Expression")
        );
        inputBox.setMaxLength(256);
        inputBox.setResponder(this::onInputChanged);
        inputBox.setCentered(true);
        this.addRenderableWidget(inputBox);
        this.setInitialFocus(inputBox);

        resultBox = new EditBox(
                this.font,
                centerX - BOX_WIDTH / 2,
                startY + BOX_HEIGHT + GAP,
                BOX_WIDTH,
                BOX_HEIGHT,
                Component.literal("Result")
        );
        resultBox.setEditable(false);
        resultBox.setCentered(true);
        this.addRenderableWidget(resultBox);
    }
    //----------------------------------------------------------------------------------------------------------------------------------
    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);

        int centerX = this.width / 2;
        int startY = this.height / 2 - (BOX_HEIGHT * 2 + GAP) / 2;

        String title = "In case you are new, calc is short for calculator.";
        int titleWidth = this.font.width(title);
        graphics.text(this.font, title, centerX - titleWidth / 2, startY - this.font.lineHeight - 8, 0xFFFFFFFF, true);

        String exprLabel = "Exp:";
        int exprLabelWidth = this.font.width(exprLabel);
        int exprLabelY = startY + (BOX_HEIGHT - this.font.lineHeight) / 2; // vertically centers with the box
        graphics.text(this.font, exprLabel, centerX - BOX_WIDTH / 2 - exprLabelWidth - 6, exprLabelY, 0xFFFFFFFF, true);

        int resultY = startY + BOX_HEIGHT + GAP;
        String resultLabel = "Result:";
        int resultLabelWidth = this.font.width(resultLabel);
        int resultLabelY = resultY + (BOX_HEIGHT - this.font.lineHeight) / 2;
        graphics.text(this.font, resultLabel, centerX - BOX_WIDTH / 2 - resultLabelWidth - 6, resultLabelY, 0xFFFFFFFF, true);
    }
    //----------------------------------------------------------------------------------------------------------------------------------
    private void onInputChanged(String p_sExpression)
    {
        try {
            double nResult = evaluate(p_sExpression);
            resultBox.setValue(formatResult(nResult));
        }
        catch (Exception e)
        {
            resultBox.setValue("Calculating...");
        }
    }
    //----------------------------------------------------------------------------------------------------------------------------------
    private String formatResult(double value) {
        if (value == Math.floor(value) && !Double.isInfinite(value)) {
            return String.format("%.0f", value);
        }
        return String.format("%.10f", value).replaceAll("0+$", "").replaceAll("\\.$", "");
    }
    //----------------------------------------------------------------------------------------------------------------------------------
    private double evaluate(String p_sExpression)
    {
        p_sExpression = p_sExpression.trim();
        while (p_sExpression.contains("("))
        {
            Pattern pattern = Pattern.compile("\\([^()]*\\)");
            Matcher matcher = pattern.matcher(p_sExpression);

            if (!matcher.find()) {
                throw new IllegalArgumentException();
            }

            String sParenthesis = matcher.group();
            String sInnerExpression = sParenthesis.substring(1, sParenthesis.length() - 1);
            double nInnerResult = evaluate(sInnerExpression);
            p_sExpression = p_sExpression.replace(sParenthesis, String.valueOf(nInnerResult));
        }

        ArrayList<String> sParts = splitToParts(p_sExpression);
        ArrayList<Double> nNumbers = new ArrayList<>();
        ArrayList<String> sOperators = new ArrayList<>();
        ArrayList<Integer> nOperatorPriority = new ArrayList<>();

        for (int i = 0; i < sParts.size(); i++) {
            if (i % 2 == 0) {
                nNumbers.add(Double.parseDouble(sParts.get(i)));
            } else {
                sOperators.add(sParts.get(i));
                nOperatorPriority.add(getPriority(sParts.get(i)));
            }
        }

        while(!sOperators.isEmpty()) {
            int nMaxPrio = 0;
            int nMaxPrioPos = 0;
            for (int i = 0; i < nOperatorPriority.size(); i++) {
                if (nOperatorPriority.get(i) > nMaxPrio) {
                    nMaxPrio = nOperatorPriority.get(i);
                    nMaxPrioPos = i;
                }
            }

            double sResult = applyOperator(
                    nNumbers.get(nMaxPrioPos),
                    nNumbers.get(nMaxPrioPos + 1),
                    sOperators.get(nMaxPrioPos)
            );

            nNumbers.set(nMaxPrioPos, sResult);
            nNumbers.remove(nMaxPrioPos + 1);
            sOperators.remove(nMaxPrioPos);
            nOperatorPriority.remove(nMaxPrioPos);
        }

        return nNumbers.getFirst();
    }
    //----------------------------------------------------------------------------------------------------------------------------------
    public ArrayList<String> splitToParts(String p_sExpression)
    {
        ArrayList<String> sParts = new ArrayList<>();
        char[] sExpressionByChar = p_sExpression.toCharArray();
        sParts.add(String.valueOf(sExpressionByChar[0]));

        int nPartsCounter = 0;
        for (int i = 1; i < sExpressionByChar.length; i++) {
           if (bothCharsIntegersOrDecimals(sExpressionByChar[i], sExpressionByChar[i-1])) {
                sParts.set(nPartsCounter, sParts.get(nPartsCounter) + sExpressionByChar[i]);
           }
           else {
               sParts.add(String.valueOf(sExpressionByChar[i]));
               nPartsCounter++;
           }
        }
        return sParts;
    }
    //----------------------------------------------------------------------------------------------------------------------------------
    public boolean bothCharsIntegersOrDecimals(char p_sCharacter1, char p_sCharacter2)
    {
        return (Character.isDigit(p_sCharacter1) || p_sCharacter1 == '.')
                && (Character.isDigit(p_sCharacter2) || p_sCharacter2 == '.');
    }
    //----------------------------------------------------------------------------------------------------------------------------------
    public int getPriority(String p_sOperator) {
        if (Objects.equals(p_sOperator, "^")) {
            return 3;
        }
        if (Objects.equals(p_sOperator, "*") || Objects.equals(p_sOperator, "/")) {
            return 2;
        }
        if (Objects.equals(p_sOperator, "+") || Objects.equals(p_sOperator, "-")) {
            return 1;
        }
        return 0;
    }
    //----------------------------------------------------------------------------------------------------------------------------------
    public double applyOperator(double p_nNumber1, double p_nNumber2, String p_sOperator)
    {
        switch (p_sOperator) {
            case "*":
                return p_nNumber1 * p_nNumber2;
            case "/":
                return p_nNumber1 / p_nNumber2;
            case "+":
                return p_nNumber1 + p_nNumber2;
            case "-":
                return p_nNumber1 - p_nNumber2;
            case "^":
                return pow(p_nNumber1, p_nNumber2);
        }
        return 0;
    }
    //----------------------------------------------------------------------------------------------------------------------------------
}