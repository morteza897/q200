# NIGHT MATH Calculator Engine

یک کتابخانهٔ Java مستقل و مشترک برای استفاده در هر شش اپلیکیشن پایه‌های ۷ تا ۱۲.

## اجرای آزمون‌ها
از پوشهٔ `night-math` دستور `gradle :calculator-engine:test` را اجرا کنید.

## API
```java
ExpressionEngine engine = new ExpressionEngine();
CalculationResult result = engine.evaluate("(12+8)/4");
String answer = result.toPlainString();
```

## امکانات پیاده‌سازی‌شده در این نسخه
- چهار عمل اصلی، باقی‌مانده و تقدم عملیات
- پرانتز و علامت یکانی مثبت/منفی
- توان عددی
- فاکتوریل اعداد صحیح نامنفی تا ۵۰۰
- ثابت‌های pi و e
- sqrt، sin، cos، tan، توابع معکوس مثلثاتی، ln، log، abs، floor، ceil، round و exp
- دقت محاسبات اعشاری با BigDecimal برای عملیات پایه
- خطاهای قابل‌نمایش برای تقسیم بر صفر و دامنه‌های نامعتبر

## محدودیت‌های صریح این نسخه
این هنوز «ماشین‌حساب کامل نهایی» نیست. کسر و رادیکالِ ساختاری در رابط، ورودی ماتریسی، اعداد مختلط، حل معادله، مشتق/انتگرال نمادین، نمودار، حالت درجه/رادیان قابل‌انتخاب و دقت نمادین هنوز پیاده‌سازی نشده‌اند. توابع مثلثاتی و توان‌های غیرصحیح از محاسبات double استفاده می‌کنند و برای کاربردهای حساس باید آزمون دقت گسترده‌تری بگذرانند.


## قابلیت‌های اضافه‌شده
- حالت زاویه RAD و DEG (RAD پیش‌فرض).
- ضرب ضمنی مانند 2pi و 3(4+1).
- توان صحیح با BigDecimal و دقت بالاتر؛ توان غیرصحیح همچنان تقریبی است.
- پشتیبانی از ارقام فارسی و عربی و نماد رادیکال پیشوندی.
- کلاس RationalNumber برای محاسبات دقیق کسرها؛ هنوز به تجزیه‌گر عبارت متصل نشده است.

## تضمین آفلاین
این ماژول فقط Java محلی است و هیچ درخواست شبکه‌ای انجام نمی‌دهد. اپ‌های اندروید باید محتوای درسی و فایل‌های موردنیاز را داخل APK بسته‌بندی کنند. قابلیت‌های کامل کسر ساختاری، حل معادله، ماتریس، اعداد مختلط، مشتق، انتگرال و نمودار هنوز در دست توسعه‌اند.


## افزونه‌های محاسباتی جدید
- ماتریس: جمع، تفریق، ضرب، ترانهاده، دترمینان و وارون با محاسبات BigDecimal.
- عدد مختلط: جمع، تفریق، ضرب، تقسیم، مزدوج، اندازه و نمایش متنی.
- کسر دقیق: ساده‌سازی و چهار عمل اصلی با BigInteger.
- برای ماتریس و اعداد مختلط، کلاس‌های محاسباتی مستقل اضافه شده‌اند؛ هنوز رابط ورودی/نمایش آن‌ها به اپ اندروید وصل نشده است.

- Named-variable evaluation (for example `x^2+2x+1` with a supplied value for `x`) and an adapter that samples expression functions for graphing.
- Polynomial evaluation, addition/multiplication, symbolic polynomial derivative and antiderivative, and real roots for degree 1–2.
- Linear/quadratic equation solving and descriptive statistics (mean, median, mode, range, population/sample variance).

- Exact fraction-expression evaluation with rational parentheses, decimal-to-rational conversion, implicit multiplication, integer powers, factorials, and exact square roots of rational perfect squares (for example `(1/2)/(1/3)` returns `3/2` and `√(9/16)` returns `3/4`).
- Numerical derivative (central differences), definite integral (composite Simpson rule), and bisection root-finding for local functions. Numerical methods are approximations and require valid finite intervals/functions.


## رفتار حالت کسر دقیق
- دکمهٔ کسر، قالب `() / ()` را در ورودی می‌گذارد تا صورت و مخرج جداگانه تکمیل شوند.
- رادیکال‌های دارای جواب کسری دقیق، مانند `√(9/16)`، دقیق محاسبه می‌شوند.
- رادیکال‌های گنگ مانند `√2` در حالت کسر دقیق پذیرفته نمی‌شوند؛ برای آن‌ها حالت اعشاری را انتخاب کنید.
- ضرب ضمنی مانند `2(1+2)` و حافظهٔ Ans در حالت کسر دقیق نیز پشتیبانی می‌شود.
