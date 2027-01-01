# أخبار اليمن والبحر الأحمر

تطبيق أندرويد خفيف لأخبار اليمن والبحر الأحمر العسكرية والأمنية، بتكلفة تشغيل صفرية.

- `backend/` مجمّع الأخبار (`aggregator.py`) ومرسل الإشعارات (`fcm_sender.py`)
- البيانات المنشورة: https://jjhaonen-ux.github.io/yemen-redsea-news/feed.json
- حالة المصادر: https://jjhaonen-ux.github.io/yemen-redsea-news/status.json

## إعداد Firebase (مرة واحدة)

لا ترسل أي مفتاح في المحادثة ولا ترفعه إلى المستودع.

1. افتح https://console.firebase.google.com ثم Create a project (بدون Google Analytics).
2. داخل المشروع: Add app ثم Android. اسم الحزمة: `com.jjhaonen.yemennews`. نزّل `google-services.json`.
3. من Project settings ثم Service accounts: اضغط Generate new private key، وسينزل ملف JSON.
4. افتح https://github.com/jjhaonen-ux/yemen-redsea-news/settings/secrets/actions
5. أضف سرّين بزر New repository secret، والقيمة هي محتوى الملف كاملاً:
   - `GOOGLE_SERVICES_JSON` (ملف الخطوة 2)
   - `FIREBASE_SERVICE_ACCOUNT` (ملف الخطوة 3)

- خريطة المحافظات: geoBoundaries YEM ADM1 (Natural Earth، ملكية عامة). حدود المناطق البحرية تقريبية.
