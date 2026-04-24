import { ethers } from "ethers";
import { createRequire } from "module";
import { RPC_URL, CONTRACT_ADDRESS, PRIVATE_KEY, PLUCKING_ADDRESS } from "../src/config/env.js";

const require = createRequire(import.meta.url);
const rawJson = require("../abi/TeaTraceability.json");
const ABI = Array.isArray(rawJson) ? rawJson : rawJson.abi;

async function main() {
    const provider = new ethers.JsonRpcProvider(RPC_URL);
    const ownerWallet = new ethers.Wallet(PRIVATE_KEY, provider); // ini harus OWNER kontrak
    const contract = new ethers.Contract(CONTRACT_ADDRESS, ABI, ownerWallet);

    console.log("Owner:", await contract.owner());
    console.log("Sender:", ownerWallet.address);

    const tx = await contract.grantRole(PLUCKING_ADDRESS, "Plucking");
    console.log("grantRole tx.hash:", tx.hash);
    await tx.wait();
    console.log("done");
}

main().catch(console.error);
