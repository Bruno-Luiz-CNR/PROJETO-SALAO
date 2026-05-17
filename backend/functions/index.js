const functions = require("firebase-functions");
const admin = require("firebase-admin");

admin.initializeApp();

// 🧹 Remove usuário do Authentication + Firestore
exports.removerUsuario = functions.https.onCall(async (data, context) => {
    const email = data.email;

    if (!email) {
        return { success: false, error: "Email não informado" };
    }

    try {
        // 🔍 Buscar usuário pelo e-mail no Authentication
        const userRecord = await admin.auth().getUserByEmail(email);

        // ❌ Remover do Authentication
        await admin.auth().deleteUser(userRecord.uid);

        // ❌ Remover do Firestore
        const db = admin.firestore();
        const snap = await db.collection("usuarios").where("email", "==", email).get();

        snap.forEach(doc => doc.ref.delete());

        return { success: true };
    } catch (err) {
        return { success: false, error: err.message };
    }
});
