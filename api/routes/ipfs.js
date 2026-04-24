// api/routes/ipfs.js
import express from "express";
import multer from "multer";
import fs from "fs";
import axios from "axios";
import FormData from "form-data";

const router = express.Router();
const upload = multer({ dest: "uploads/" });

// POST /ipfs/pin
router.post("/pin", upload.single("file"), async (req, res) => {
    try {
        const file = req.file;

        if (!file) {
            return res.status(400).json({ error: "No file uploaded" });
        }

        console.log("File diterima:", file.path, file.originalname);

        const data = new FormData();
        data.append("file", fs.createReadStream(file.path));

        const response = await axios.post(
            "https://api.pinata.cloud/pinning/pinFileToIPFS",
            data,
            {
                maxBodyLength: Infinity,
                headers: {
                    ...data.getHeaders(),
                    Authorization: process.env.PINATA_JWT,
                },
            }
        );

        console.log("Respon Pinata:", response.data);

        const cid = response.data.IpfsHash;
        return res.json({ cid: `ipfs://${cid}` });
    } catch (err) {
        console.error("Pinata error status:", err.response?.status);
        console.error("Pinata error data:", err.response?.data);
        console.error("Pinata error message:", err.message);

        return res.status(500).json({
            error: "Pinning failed",
            details: err.response?.data || err.message,
        });
    }
});

export default router;
