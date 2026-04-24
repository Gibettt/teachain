// src/controllers/rolesController.js
import { contract } from "../services/contract.js";

export async function checkRole(req, res) {
    try {
        const { address, role } = req.body;

        if (!address || !role) {
            return res.status(400).json({
                allowed: false,
                message: "address dan role wajib diisi",
            });
        }
        // ✅ ADMIN = owner()
        if (role.toLowerCase() === "admin") {
            const owner = await contract.owner();
            const allowed = owner.toLowerCase() === address.toLowerCase();

            return res.json({
                allowed,
                message: allowed ? "Admin valid (owner)" : "Anda bukan admin (bukan owner kontrak)",
            });
        }

        // ✅ ROLE lain = hasRole(address, roleName)
        const allowed = await contract.hasRole(address, role);

        return res.json({
            allowed,
            message: allowed ? "Role valid" : "Wallet ini belum memiliki role tersebut",
        });
    } catch (err) {
        console.error("Error /roles/check:", err);
        return res.status(500).json({
            allowed: false,
            message: "Gagal cek role di smart contract",
        });
    }
}
