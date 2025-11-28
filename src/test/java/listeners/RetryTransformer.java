package listeners;

import org.testng.IAnnotationTransformer;
import org.testng.annotations.ITestAnnotation;
import utils.retry.RetryAnalyzer;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;

public class RetryTransformer implements IAnnotationTransformer {
    @Override
    public void transform(ITestAnnotation a, Class testClass, Constructor testConstructor, Method testMethod) {
        if (a.getRetryAnalyzerClass() == null) {
            a.setRetryAnalyzer(RetryAnalyzer.class);
        }
    }
}
