
static String normalize(String s) {
    s = s.toLowerCase(Locale.ROOT)
            .replace('ي', 'ی')
            .replace('ك', 'ک')
            .replace('‌', ' ')
            .replace('٫', '.');

    // تبدیل اعداد فارسی و عربی به انگلیسی
    for (int i = 0; i < 10; i++) {
        s = s.replace((char) ('۰' + i), (char) ('0' + i))
             .replace((char) ('٠' + i), (char) ('0' + i));
    }

    // تبدیل عبارت‌های گفتاری به عملگر ریاضی
    s = s.replace("ضرب در", " × ")
         .replace("ضربدر", " × ")
         .replace("ضرب", " × ")
         .replace("تقسیم بر", " ÷ ")
         .replace("تقسیم", " ÷ ")
         .replace("به علاوه", " + ")
         .replace("بعلاوه", " + ")
         .replace("به اضافه", " + ")
         .replace("اضافه", " + ")
         .replace("جمع", " + ")
         .replace("منهای", " − ")
         .replace("منها", " − ")
         .replace("تفریق", " − ")
         .replace("به توان", " ^ ")
         .replace("مساوی است", " ")
         .replace("مساوی", " ")
         .replace("چند می شود", " ")
         .replace("چند میشود", " ")
         .replace("*", " × ")
         .replace("/", " ÷ ")
         .replace("-", " − ")
         .replace("=", " ");

    String[] words = {
        "صفر","یک","دو","سه","چهار","پنج","شش","هفت","هشت","نه",
        "ده","یازده","دوازده","سیزده","چهارده","پانزده","شانزده",
        "هفده","هجده","نوزده","بیست","سی","چهل","پنجاه","شصت",
        "هفتاد","هشتاد","نود","صد","دویست","سیصد","چهارصد",
        "پانصد","ششصد","هفتصد","هشتصد","نهصد","هزار","میلیون"
    };

    int[] vals = {
        0,1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,17,18,19,
        20,30,40,50,60,70,80,90,100,200,300,400,500,600,
        700,800,900,1000,1000000
    };

    StringBuilder out = new StringBuilder();
    String[] tokens = s.trim().split("\\s+");

    long total = 0, part = 0;
    boolean pending = false;

    for (String t : tokens) {
        if (t.isEmpty()) continue;

        int idx = Arrays.asList(words).indexOf(t);

        if (idx >= 0) {
            int v = vals[idx];
            pending = true;

            if (v >= 1000) {
                total += (part == 0 ? 1 : part) * v;
                part = 0;
            } else {
                part += v;
            }
        } else if (t.equals("و") && pending) {
            // اتصال اجزای عدد
        } else {
            if (pending) {
                out.append(total + part);
                total = 0;
                part = 0;
                pending = false;
            }
            out.append(t);
        }
    }

    if (pending) {
        out.append(total + part);
    }

    return out.toString().replace(" ", "");
}
