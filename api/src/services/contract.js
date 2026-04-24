// src/services/contract.js
import { ethers } from "ethers";
import { createRequire } from "module";
import { RPC_URL, CONTRACT_ADDRESS } from "../config/env.js";

const require = createRequire(import.meta.url);

const json = require("../../abi/TeaTraceability.json");
export const ABI = Array.isArray(json) ? json : json.abi;

export const provider = new ethers.JsonRpcProvider(RPC_URL);
export const contract = new ethers.Contract(CONTRACT_ADDRESS, ABI, provider);

export { CONTRACT_ADDRESS };