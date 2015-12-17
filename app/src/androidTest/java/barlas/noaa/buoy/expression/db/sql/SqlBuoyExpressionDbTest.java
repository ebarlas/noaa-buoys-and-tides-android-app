package barlas.noaa.buoy.expression.db.sql;

import android.test.AndroidTestCase;

import junit.framework.Assert;

import java.util.Collections;
import java.util.List;

import barlas.noaa.buoy.BuoyMetric;
import barlas.noaa.buoy.expression.BuoyExpression;
import barlas.noaa.buoy.expression.BuoyFunction;
import barlas.noaa.buoy.expression.BuoyFunctionOperand;
import barlas.noaa.buoy.expression.BuoyLiteralOperand;
import barlas.noaa.buoy.expression.BuoyOperator;

public class SqlBuoyExpressionDbTest extends AndroidTestCase {

    public void testSqlBuoyExpressionDb() throws Exception {
        SqlBuoyExpressionDbHelper helper = new SqlBuoyExpressionDbHelper(getContext());
        SqlBuoyExpressionDb db = new SqlBuoyExpressionDb(helper);

        String name = "wave height greater than 5 feet";
        BuoyExpression expression = new BuoyExpression(
                BuoyOperator.GREATER_THAN,
                new BuoyFunctionOperand(BuoyMetric.WAVE_HEIGHT, BuoyFunction.AVERAGE, 3, 0),
                new BuoyLiteralOperand(5.0));

        List<BuoyExpression> expressions = Collections.singletonList(expression);
        db.setExpressions(name, expressions);

        List<BuoyExpression> queried = db.getExpressions(name);
        Assert.assertEquals(expressions, queried);

        List<String> names = db.getNames();
        Assert.assertEquals(Collections.singletonList(name), names);

        String newName = "new wave height rule";
        db.renameExpressions(name, newName);

        names = db.getNames();
        Assert.assertEquals(Collections.singletonList(newName), names);

        queried = db.getExpressions(newName);
        Assert.assertEquals(expressions, queried);
    }

}
